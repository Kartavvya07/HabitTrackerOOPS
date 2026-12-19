import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Convert a consistent Room v5 SQLite snapshot to a MySQL 8 SQL file. */
public final class ExportRoom {
    private static final Map<String, Integer> COLUMN_LIMITS = Map.of(
            "id", 512,
            "habit_id", 512,
            "tracking_mode", 64
    );

    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile("\"tableName\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern COLUMN_NAME_PATTERN = Pattern.compile("\"columnName\"\\s*:\\s*\"([^\"]+)\"");

    private ExportRoom() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.err.println("Usage: java ExportRoom.java <snapshot.db> <destination.sql>");
            System.exit(1);
        }

        Path snapshot = Path.of(args[0]).toAbsolutePath().normalize();
        Path destination = Path.of(args[1]).toAbsolutePath().normalize();
        if (!Files.isRegularFile(snapshot)) {
            throw new IOException("Snapshot file not found: " + snapshot);
        }

        Path baseDir = resolveMysqlDir();
        Path schemaJson = baseDir.resolve("../../android/app/schemas/com.habittracker.app.data.db.AppDatabase/5.json")
                .normalize();
        Path schemaSql = baseDir.resolve("schema.sql");
        String sqlite3 = findSqlite3();

        if (!Files.isRegularFile(schemaJson)) {
            throw new IOException("Room schema file not found: " + schemaJson);
        }
        if (!Files.isRegularFile(schemaSql)) {
            throw new IOException("MySQL schema file not found: " + schemaSql);
        }

        boolean created = false;
        try (BufferedWriter output = Files.newBufferedWriter(
                destination, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW)) {
            created = true;
            export(sqlite3, snapshot, schemaJson, schemaSql, output);
        } catch (Exception ex) {
            if (created) {
                Files.deleteIfExists(destination);
            }
            throw ex;
        }
    }

    private static Path resolveMysqlDir() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (Files.isRegularFile(cwd.resolve("database/mysql/schema.sql"))) {
            return cwd.resolve("database/mysql");
        }
        if (Files.isRegularFile(cwd.resolve("schema.sql"))) {
            return cwd;
        }
        throw new IllegalStateException("Run from repository root or database/mysql directory.");
    }

    private static String findSqlite3() {
        String env = System.getenv("SQLITE3");
        if (env != null && !env.isBlank() && Files.isExecutable(Path.of(env))) {
            return env;
        }
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null) {
            Path sdkSqlite = Path.of(localAppData, "Android", "Sdk", "platform-tools", "sqlite3.exe");
            if (Files.isRegularFile(sdkSqlite)) {
                return sdkSqlite.toString();
            }
        }
        String androidHome = System.getenv("ANDROID_HOME");
        if (androidHome != null) {
            Path sdkSqlite = Path.of(androidHome, "platform-tools", isWindows() ? "sqlite3.exe" : "sqlite3");
            if (Files.isRegularFile(sdkSqlite)) {
                return sdkSqlite.toString();
            }
        }
        return "sqlite3";
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static void export(String sqlite3, Path snapshot, Path schemaJson, Path schemaSql,
                               BufferedWriter output) throws IOException, InterruptedException {
        Map<String, List<String>> entities = parseEntities(Files.readString(schemaJson, StandardCharsets.UTF_8));
        if (entities.isEmpty()) {
            throw new IllegalStateException("No entities found in " + schemaJson);
        }

        String userVersion = runSqlite(sqlite3, snapshot, "PRAGMA user_version;").trim();
        if (!"5".equals(userVersion)) {
            throw new IllegalArgumentException("Open the database in the Room v5 app before exporting (found user_version=" + userVersion + ")");
        }
        String fkCheck = runSqlite(sqlite3, snapshot, "PRAGMA foreign_key_check;").trim();
        if (!fkCheck.isEmpty()) {
            throw new IllegalArgumentException("Source contains broken foreign keys:\n" + fkCheck);
        }

        output.write(Files.readString(schemaSql, StandardCharsets.UTF_8));
        output.write("\nSTART TRANSACTION;\n");

        for (Map.Entry<String, List<String>> entry : entities.entrySet()) {
            String table = entry.getKey();
            List<String> columns = entry.getValue();

            Set<String> actualColumns = readTableColumns(sqlite3, snapshot, table);
            if (!new HashSet<>(columns).equals(actualColumns)) {
                throw new IllegalArgumentException("Unexpected columns in " + table + ": " + actualColumns);
            }

            String columnList = String.join(", ", columns.stream().map(c -> "`" + c + "`").toList());
            String query = buildRowExportQuery(table, columns);
            String raw = runSqlite(sqlite3, snapshot, query);

            int count = 0;
            for (String line : raw.split("\\R")) {
                if (line.isEmpty()) continue;
                if (!line.startsWith("R|")) {
                    throw new IllegalStateException("Unexpected sqlite3 output for " + table + ": " + line);
                }
                String[] cells = line.substring(2).split("\\|", -1);
                if (cells.length != columns.size()) {
                    throw new IllegalStateException("Column count mismatch in " + table + ": expected " + columns.size() + ", got " + cells.length);
                }
                List<String> sqlValues = new ArrayList<>(columns.size());
                for (int i = 0; i < columns.size(); i++) {
                    sqlValues.add(formatCell(columns.get(i), cells[i]));
                }
                output.write("INSERT INTO `" + table + "` (" + columnList + ") VALUES (" + String.join(", ", sqlValues) + ");\n");
                count++;
            }

            output.write("SELECT '" + table + "' AS table_name, " + count + " AS expected, COUNT(*) AS imported FROM `" + table + "`;\n");
        }

        output.write("COMMIT;\n");
    }

    private static String buildRowExportQuery(String table, List<String> columns) {
        List<String> parts = new ArrayList<>(columns.size());
        for (String col : columns) {
            String q = "`" + col + "`";
            parts.add("typeof(" + q + ") || ':' || CASE "
                    + "WHEN typeof(" + q + ") = 'text' THEN hex(CAST(" + q + " AS BLOB)) "
                    + "WHEN typeof(" + q + ") = 'integer' THEN CAST(" + q + " AS TEXT) "
                    + "ELSE '' END");
        }
        return "SELECT 'R|' || " + String.join(" || '|' || ", parts) + " FROM `" + table + "`;";
    }

    private static String formatCell(String column, String encoded) {
        int sep = encoded.indexOf(':');
        if (sep < 0) {
            throw new IllegalStateException("Malformed cell encoding for " + column + ": " + encoded);
        }
        String type = encoded.substring(0, sep);
        String payload = encoded.substring(sep + 1);
        return switch (type) {
            case "null" -> "NULL";
            case "integer" -> payload;
            case "text" -> {
                byte[] bytes = HexFormat.of().parseHex(payload);
                String text = new String(bytes, StandardCharsets.UTF_8);
                Integer limit = COLUMN_LIMITS.get(column);
                if (limit != null && text.codePointCount(0, text.length()) > limit) {
                    throw new IllegalArgumentException(column + " exceeds MySQL limit of " + limit + " characters");
                }
                yield "CONVERT(X'" + payload.toLowerCase() + "' USING utf8mb4)";
            }
            default -> throw new IllegalArgumentException("Unexpected SQLite type '" + type + "' in " + column);
        };
    }

    private static Set<String> readTableColumns(String sqlite3, Path snapshot, String table)
            throws IOException, InterruptedException {
        String out = runSqlite(sqlite3, snapshot, "SELECT name FROM pragma_table_info('" + table + "');");
        Set<String> cols = new HashSet<>();
        for (String line : out.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) cols.add(trimmed);
        }
        return cols;
    }

    private static Map<String, List<String>> parseEntities(String json) {
        Map<String, List<String>> entities = new LinkedHashMap<>();
        int entitiesIdx = json.indexOf("\"entities\"");
        if (entitiesIdx < 0) {
            throw new IllegalArgumentException("Invalid Room schema JSON: missing entities");
        }
        int searchFrom = entitiesIdx;
        Matcher tableMatcher = TABLE_NAME_PATTERN.matcher(json);
        while (tableMatcher.find(searchFrom)) {
            String tableName = tableMatcher.group(1);
            int tablePos = tableMatcher.end();
            int fieldsIdx = json.indexOf("\"fields\"", tablePos);
            int nextTableIdx = json.indexOf("\"tableName\"", tablePos);
            if (fieldsIdx < 0 || (nextTableIdx >= 0 && nextTableIdx < fieldsIdx)) {
                searchFrom = tablePos;
                continue;
            }
            int fieldsStart = json.indexOf('[', fieldsIdx);
            int fieldsEnd = findMatchingBracket(json, fieldsStart);
            String fieldsSection = json.substring(fieldsStart, fieldsEnd + 1);
            List<String> columns = new ArrayList<>();
            Matcher colMatcher = COLUMN_NAME_PATTERN.matcher(fieldsSection);
            while (colMatcher.find()) {
                columns.add(colMatcher.group(1));
            }
            entities.put(tableName, columns);
            searchFrom = fieldsEnd + 1;
        }
        return entities;
    }

    private static int findMatchingBracket(String text, int openIndex) {
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = openIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (inString) {
                if (c == '\\') escaped = true;
                else if (c == '"') inString = false;
                continue;
            }
            if (c == '"') inString = true;
            else if (c == '[') depth++;
            else if (c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        throw new IllegalArgumentException("Unclosed JSON array in schema file");
    }

    private static String runSqlite(String sqlite3, Path snapshot, String sql)
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(
                sqlite3, "-readonly", "-batch", "-noheader", snapshot.toString(), sql);
        pb.redirectErrorStream(false);
        Process p = pb.start();
        String stdout = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String stderr = new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        int code = p.waitFor();
        if (code != 0) {
            throw new IllegalStateException("sqlite3 failed (" + code + "): " + stderr.trim());
        }
        return stdout;
    }
}
