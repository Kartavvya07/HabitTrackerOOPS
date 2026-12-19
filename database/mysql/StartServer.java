import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/** Starts local MySQL 8.4 and the Java JDBC HabitServer API without PowerShell. */
public final class StartServer {
    private static final int MYSQL_PORT = 3308;
    private static final int API_PORT = 8787;
    private static final SecureRandom RNG = new SecureRandom();

    private StartServer() {}

    public static void main(String[] args) throws Exception {
        boolean showKey = false;
        for (String arg : args) {
            if ("--show-key".equalsIgnoreCase(arg) || "-ShowKey".equalsIgnoreCase(arg)) {
                showKey = true;
            }
        }

        boolean windows = isWindows();
        Path root = resolveRoot(windows);
        Path bin = root.resolve("mysql-8.4.8-winx64").resolve("bin");
        Path data = root.resolve("data");
        Path credentialsFile = root.resolve("credentials.properties");
        Path legacyCredentials = root.resolve("credentials.xml");
        Path initSql = root.resolve("bootstrap.sql");
        Path scriptDir = resolveMysqlDir();

        Files.createDirectories(root);
        Properties creds = loadOrCreateCredentials(credentialsFile, legacyCredentials, data);

        if (showKey) {
            System.out.println(creds.getProperty("token"));
            return;
        }

        String mysqld = windows ? bin.resolve("mysqld.exe").toString() : "mysqld";
        String mysql = windows ? bin.resolve("mysql.exe").toString() : "mysql";

        if (!Files.exists(data)) {
            String schema = Files.readString(scriptDir.resolve("schema.sql"), StandardCharsets.UTF_8);
            schema = schema.replaceAll("(?m)^--.*", "")
                    .replaceAll("\\s+", " ")
                    .replace("; ", ";\n");
            String bootstrap = "ALTER USER 'root'@'localhost' IDENTIFIED BY '" + creds.getProperty("admin") + "';\n"
                    + "CREATE DATABASE habit_tracker CHARACTER SET utf8mb4;\n"
                    + "USE habit_tracker;\n"
                    + schema + "\n"
                    + "CREATE USER 'habit_api'@'127.0.0.1' IDENTIFIED BY '" + creds.getProperty("user") + "';\n"
                    + "GRANT SELECT, INSERT, DELETE ON habit_tracker.* TO 'habit_api'@'127.0.0.1';\n";
            Files.writeString(initSql, bootstrap, StandardCharsets.US_ASCII);

            int initCode = runInherit(List.of(
                    mysqld, "--no-defaults", "--initialize-insecure", "--datadir=" + data));
            if (initCode != 0) {
                throw new IllegalStateException("MySQL initialization failed. Check the data directory log.");
            }
        }

        if (!isPortListening("127.0.0.1", MYSQL_PORT)) {
            List<String> options = new ArrayList<>(List.of(
                    mysqld, "--no-defaults", "--datadir=" + data,
                    "--bind-address=127.0.0.1", "--port=" + MYSQL_PORT,
                    "--mysqlx=OFF", "--innodb-buffer-pool-size=64M", "--max-connections=20"));
            if (Files.exists(initSql)) {
                options.add("--init-file=" + initSql);
            }
            Process mysqlProc = new ProcessBuilder(options)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            boolean ready = false;
            for (int attempt = 0; attempt < 30; attempt++) {
                if (!mysqlProc.isAlive()) {
                    throw new IllegalStateException("MySQL stopped. Check the data directory log.");
                }
                if (isPortListening("127.0.0.1", MYSQL_PORT)) {
                    ready = true;
                    break;
                }
                Thread.sleep(1000);
            }
            if (!ready) {
                throw new IllegalStateException("Timed out waiting for MySQL on port " + MYSQL_PORT);
            }
        }

        if (isPortListening("127.0.0.1", API_PORT)) {
            System.out.println("Port " + API_PORT + " is already in use. Check the running API.");
            return;
        }

        // Existing v4 installations need both focus tables before accepting sync.
        String upgradeSql = Files.readString(scriptDir.resolve("upgrade_v5.sql"), StandardCharsets.UTF_8);
        ProcessBuilder upgradePb = new ProcessBuilder(
                mysql, "--no-defaults", "--host=127.0.0.1", "--port=" + MYSQL_PORT,
                "--user=root", "--ssl-mode=REQUIRED", "habit_tracker");
        upgradePb.environment().put("MYSQL_PWD", creds.getProperty("admin"));
        upgradePb.redirectError(ProcessBuilder.Redirect.INHERIT);
        upgradePb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process upgradeProc = upgradePb.start();
        try (OutputStream stdin = upgradeProc.getOutputStream()) {
            stdin.write(upgradeSql.getBytes(StandardCharsets.UTF_8));
        }
        if (upgradeProc.waitFor() != 0) {
            throw new IllegalStateException("Focus table migration failed.");
        }

        Map<String, String> libraries = new LinkedHashMap<>();
        libraries.put("mysql.jar", "com/mysql/mysql-connector-j/9.3.0/mysql-connector-j-9.3.0.jar");
        libraries.put("json.jar", "org/json/json/20250517/json-20250517.jar");
        HttpClient http = HttpClient.newHttpClient();
        for (Map.Entry<String, String> lib : libraries.entrySet()) {
            Path target = root.resolve(lib.getKey());
            if (!Files.exists(target)) {
                Path part = root.resolve(lib.getKey() + ".part");
                URI uri = URI.create("https://repo.maven.apache.org/maven2/" + lib.getValue());
                HttpRequest req = HttpRequest.newBuilder(uri).GET().build();
                HttpResponse<Path> resp = http.send(req, HttpResponse.BodyHandlers.ofFile(part));
                if (resp.statusCode() != 200) {
                    Files.deleteIfExists(part);
                    throw new IllegalStateException("Failed to download " + lib.getKey() + " (HTTP " + resp.statusCode() + ")");
                }
                Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }

        Path serverJava = scriptDir.resolve("HabitServer.java");
        int javacCode = runInherit(List.of(
                "javac", "-cp", root.resolve("*").toString(), "-d", root.toString(), serverJava.toString()));
        if (javacCode != 0) {
            throw new IllegalStateException("Java compilation failed.");
        }

        String cp = windows ? ".;*" : ".:*";
        ProcessBuilder apiPb = new ProcessBuilder("java", "-Xmx384m", "-cp", cp, "HabitServer");
        apiPb.directory(root.toFile());
        apiPb.redirectOutput(root.resolve("api.log").toFile());
        apiPb.redirectError(root.resolve("api.err").toFile());
        Map<String, String> env = apiPb.environment();
        env.put("HABIT_JDBC", "jdbc:mysql://127.0.0.1:" + MYSQL_PORT + "/habit_tracker?sslMode=REQUIRED&tinyInt1isBit=false");
        env.put("HABIT_USER", "habit_api");
        env.put("HABIT_PASSWORD", creds.getProperty("user"));
        env.put("HABIT_TOKEN", creds.getProperty("token"));

        Process api = apiPb.start();
        Thread.sleep(3000);
        if (!api.isAlive()) {
            throw new IllegalStateException("Server failed. See " + root.resolve("api.err"));
        }
        Files.deleteIfExists(initSql);
        System.out.println("Habit API started on 127.0.0.1:" + API_PORT);
    }

    private static Properties loadOrCreateCredentials(Path file, Path legacyXml, Path dataDir) throws IOException {
        Properties props = new Properties();
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            }
            return props;
        }
        if (Files.exists(dataDir)) {
            String note = Files.exists(legacyXml)
                    ? " Found legacy PowerShell DPAPI file " + legacyXml + "; migrate its secrets into " + file + " to continue using the existing data directory."
                    : "";
            throw new IllegalStateException("Existing MySQL data requires its original credentials in " + file + "." + note);
        }
        props.setProperty("admin", randomHex());
        props.setProperty("user", randomHex());
        props.setProperty("token", randomHex());
        try (OutputStream out = Files.newOutputStream(file)) {
            props.store(out, "HabitTracker local MySQL credentials");
        }
        return props;
    }

    private static String randomHex() {
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        return HexFormat.of().withUpperCase().formatHex(bytes);
    }

    private static boolean isPortListening(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 500);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    private static int runInherit(List<String> command) throws IOException, InterruptedException {
        return new ProcessBuilder(command).inheritIO().start().waitFor();
    }

    private static Path resolveRoot(boolean windows) {
        String local = System.getenv("LOCALAPPDATA");
        if (windows && local != null && !local.isBlank()) {
            return Path.of(local, "HabitTrackerServer");
        }
        return Path.of(System.getProperty("user.home"), ".local", "share", "HabitTrackerServer");
    }

    private static Path resolveMysqlDir() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (Files.isRegularFile(cwd.resolve("database/mysql/HabitServer.java"))) {
            return cwd.resolve("database/mysql");
        }
        if (Files.isRegularFile(cwd.resolve("HabitServer.java"))) {
            return cwd;
        }
        throw new IllegalStateException("Run from repository root or database/mysql directory.");
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
