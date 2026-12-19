import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared helper for running the GitHub CLI (gh) and parsing JSON without external libraries. */
final class Gh {
    static final String OWNER = "Kartavvya07";
    static final String REPO = "Kartavvya07/Habit-Tracker";
    static final String PROJECT_TITLE = "Habit Tracker Roadmap";

    record Result(int exitCode, String stdout, String stderr) {
        String combined() {
            return stdout + (stderr.isEmpty() ? "" : "\n" + stderr);
        }
    }

    private static final String GH_EXE = resolveGh();

    private Gh() {}

    private static String resolveGh() {
        Path windowsDefault = Path.of("C:\\Program Files\\GitHub CLI\\gh.exe");
        if (Files.isRegularFile(windowsDefault)) {
            return windowsDefault.toString();
        }
        return "gh";
    }

    static Result run(String... args) {
        List<String> command = new ArrayList<>(args.length + 1);
        command.add(GH_EXE);
        command.addAll(List.of(args));
        return run(command);
    }

    static Result run(List<String> args) {
        List<String> command = new ArrayList<>(args.size() + 1);
        command.add(GH_EXE);
        command.addAll(args);
        try {
            Process p = new ProcessBuilder(command).start();
            String stdout = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String stderr = new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            int code = p.waitFor();
            return new Result(code, stdout, stderr);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            return new Result(1, "", ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> parseList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            Object parsed = new JsonParser(json).parse();
            if (parsed instanceof List<?> list) {
                return (List<Map<String, Object>>) list;
            }
            if (parsed instanceof Map<?, ?> map && map.get("projects") instanceof List<?> projects) {
                return (List<Map<String, Object>>) projects;
            }
        } catch (IllegalArgumentException ignored) {
            // Match original PowerShell catch { @() } behavior.
        }
        return List.of();
    }

    static String str(Map<String, Object> obj, String key) {
        Object value = obj.get(key);
        return value == null ? "" : value.toString();
    }

    static int intVal(Map<String, Object> obj, String key) {
        Object value = obj.get(key);
        if (value instanceof Number n) return n.intValue();
        try {
            return value == null ? 0 : Integer.parseInt(value.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    static void banner(String... lines) {
        System.out.println("====================================================");
        for (String line : lines) {
            System.out.println("  " + line);
        }
        System.out.println("====================================================");
    }

    private static final class JsonParser {
        private final String src;
        private int pos;

        JsonParser(String src) {
            this.src = src;
        }

        Object parse() {
            skipWs();
            return parseValue();
        }

        private Object parseValue() {
            skipWs();
            if (pos >= src.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            char c = src.charAt(pos);
            return switch (c) {
                case '{' -> parseObject();
                case '[' -> parseArray();
                case '"' -> parseString();
                case 't' -> expect("true", Boolean.TRUE);
                case 'f' -> expect("false", Boolean.FALSE);
                case 'n' -> expect("null", null);
                default -> parseNumber();
            };
        }

        private Map<String, Object> parseObject() {
            pos++; // '{'
            Map<String, Object> map = new LinkedHashMap<>();
            skipWs();
            if (peek('}')) {
                pos++;
                return map;
            }
            while (true) {
                skipWs();
                String key = parseString();
                skipWs();
                if (!consume(':')) throw new IllegalArgumentException("Expected ':' at " + pos);
                map.put(key, parseValue());
                skipWs();
                if (consume('}')) return map;
                if (!consume(',')) throw new IllegalArgumentException("Expected ',' or '}' at " + pos);
            }
        }

        private List<Object> parseArray() {
            pos++; // '['
            List<Object> list = new ArrayList<>();
            skipWs();
            if (peek(']')) {
                pos++;
                return list;
            }
            while (true) {
                list.add(parseValue());
                skipWs();
                if (consume(']')) return list;
                if (!consume(',')) throw new IllegalArgumentException("Expected ',' or ']' at " + pos);
            }
        }

        private String parseString() {
            if (!consume('"')) throw new IllegalArgumentException("Expected '\"' at " + pos);
            StringBuilder sb = new StringBuilder();
            while (pos < src.length()) {
                char c = src.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    if (pos >= src.length()) throw new IllegalArgumentException("Unterminated escape");
                    char esc = src.charAt(pos++);
                    switch (esc) {
                        case '"', '\\', '/' -> sb.append(esc);
                        case 'b' -> sb.append('\b');
                        case 'f' -> sb.append('\f');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            String hex = src.substring(pos, pos + 4);
                            pos += 4;
                            sb.append((char) Integer.parseInt(hex, 16));
                        }
                        default -> sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        private Object parseNumber() {
            int start = pos;
            if (peek('-')) pos++;
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            boolean isFloat = false;
            if (peek('.')) {
                isFloat = true;
                pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            }
            if (peek('e') || peek('E')) {
                isFloat = true;
                pos++;
                if (peek('+') || peek('-')) pos++;
                while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
            }
            String token = src.substring(start, pos);
            if (token.isEmpty()) throw new IllegalArgumentException("Invalid JSON token at " + start);
            return isFloat ? Double.parseDouble(token) : Long.parseLong(token);
        }

        private Object expect(String literal, Object value) {
            if (src.startsWith(literal, pos)) {
                pos += literal.length();
                return value;
            }
            throw new IllegalArgumentException("Expected " + literal + " at " + pos);
        }

        private void skipWs() {
            while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
        }

        private boolean peek(char c) {
            return pos < src.length() && src.charAt(pos) == c;
        }

        private boolean consume(char c) {
            if (peek(c)) {
                pos++;
                return true;
            }
            return false;
        }
    }
}
