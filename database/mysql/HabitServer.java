import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;
import java.util.concurrent.Executors;
import org.json.*;

/** One private database per installation. Only this process writes the database. */
public final class HabitServer {
    private static final List<String> TABLES = List.of("habits", "habit_logs", "habit_schedules", "focus_presets", "focus_sessions");
    private static final int LIMIT = 16 * 1024 * 1024;
    private static final String TOKEN = System.getenv("HABIT_TOKEN");

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(System.getenv("HABIT_JDBC"),
                System.getenv("HABIT_USER"), System.getenv("HABIT_PASSWORD"));
    }

    public static void main(String[] args) throws IOException, SQLException {
        if (TOKEN == null || TOKEN.length() < 32) throw new IllegalArgumentException("Set HABIT_TOKEN");
        try (Connection db = connect()) {
            snapshot(db);
        }
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8787), 8);
        server.createContext("/v1/habits", HabitServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("Habit API listening on 127.0.0.1:8787");
    }

    private static void handle(HttpExchange request) throws IOException {
        try (request) {
            String auth = request.getRequestHeaders().getFirst("Authorization");
            if (auth == null || !MessageDigest.isEqual(("Bearer " + TOKEN).getBytes(StandardCharsets.UTF_8),
                    auth.getBytes(StandardCharsets.UTF_8))) {
                request.sendResponseHeaders(401, -1);
                return;
            }
            try {
                boolean write = "PUT".equals(request.getRequestMethod());
                if (!write && !"GET".equals(request.getRequestMethod())) {
                    request.sendResponseHeaders(405, -1);
                    return;
                }
                byte[] input = write ? request.getRequestBody().readNBytes(LIMIT + 1) : null;
                if (write && input.length > LIMIT) {
                    request.sendResponseHeaders(413, -1);
                    return;
                }
                byte[] result = exchange(input, request.getRequestHeaders().getFirst("If-Match"));
                if (result == null) {
                    request.sendResponseHeaders(412, -1);
                    return;
                }
                request.getResponseHeaders().set("ETag", tag(result));
                request.getResponseHeaders().set("Cache-Control", "no-store");
                request.getResponseHeaders().set("Content-Type", "application/json");
                request.sendResponseHeaders(200, result.length);
                request.getResponseBody().write(result);
            } catch (JSONException | IllegalArgumentException invalid) {
                request.sendResponseHeaders(400, -1);
            } catch (SQLException error) {
                System.err.println("MySQL error " + error.getErrorCode());
                request.sendResponseHeaders(500, -1);
            }
        }
    }

    private static String tag(byte[] data) {
        try {
            return "\"" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)) + "\"";
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static synchronized byte[] exchange(byte[] input, String expected) throws SQLException {
        try (Connection db = connect()) {
            db.setAutoCommit(false);
            try {
                byte[] before = snapshot(db);
                if (input == null) return before;
                if (!tag(before).equals(expected)) return null;
                JSONObject data = new JSONObject(new String(input, StandardCharsets.UTF_8));
                if (data.getInt("version") != 5) throw new IllegalArgumentException();
                try (Statement sql = db.createStatement()) {
                    sql.executeUpdate("DELETE FROM focus_sessions");
                    sql.executeUpdate("DELETE FROM focus_presets");
                    sql.executeUpdate("DELETE FROM habits");
                }
                for (String table : TABLES) insert(db, table, data.getJSONArray(table));
                byte[] after = snapshot(db);
                if (!data.similar(new JSONObject(new String(after, StandardCharsets.UTF_8)))) {
                    throw new IllegalArgumentException("Snapshot did not round trip");
                }
                db.commit();
                return after;
            } finally {
                db.rollback();
            }
        }
    }

    private static byte[] snapshot(Connection db) throws SQLException {
        JSONObject data = new JSONObject().put("version", 5);
        for (String table : TABLES) {
            JSONArray rows = new JSONArray();
            try (Statement sql = db.createStatement();
                 ResultSet rs = sql.executeQuery("SELECT * FROM " + table + " ORDER BY id")) {
                ResultSetMetaData meta = rs.getMetaData();
                while (rs.next()) {
                    JSONObject row = new JSONObject();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        Object value = rs.getObject(i);
                        if (value instanceof Boolean flag) value = flag ? 1 : 0;
                        row.put(meta.getColumnName(i), value == null ? JSONObject.NULL : value);
                    }
                    rows.put(row);
                }
            }
            data.put(table, rows);
        }
        return data.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void insert(Connection db, String table, JSONArray rows) throws SQLException {
        try (Statement sql = db.createStatement();
             ResultSet empty = sql.executeQuery("SELECT * FROM " + table + " LIMIT 0")) {
            ResultSetMetaData meta = empty.getMetaData();
            int size = meta.getColumnCount();
            String params = String.join(",", Collections.nCopies(size, "?"));
            try (PreparedStatement stmt = db.prepareStatement("INSERT INTO " + table + " VALUES (" + params + ")")) {
                for (int index = 0; index < rows.length(); index++) {
                    JSONObject row = rows.getJSONObject(index);
                    for (int i = 1; i <= size; i++) {
                        Object value = row.get(meta.getColumnName(i));
                        stmt.setObject(i, value == JSONObject.NULL ? null : value);
                    }
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }
        }
    }
}
