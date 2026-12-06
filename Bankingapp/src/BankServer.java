import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * A small web server for the bank demo (no framework, only the JDK + the MySQL driver).
 *
 *   Settings  -> config/db.properties      (database address, user, password, port)
 *   SQL       -> sql/tables, sql/reports, sql/options   (one .sql file per query)
 *   Web page  -> public/
 *
 *   GET /api/customer ... /api/loan                 all rows of a table menu
 *   GET /api/report/1 ... /api/report/7?customer=1  a report
 *   GET /api/options                                lists for the drop-downs
 *   anything else                                   files from the "public" folder
 */
public class BankServer {

    // ===== Folders (relative to the folder you start the server from) =====
    static final Path CONFIG_FILE = Paths.get("config", "db.properties");
    static final Path SQL_DIR = Paths.get("sql").toAbsolutePath().normalize();
    static final Path PUBLIC_DIR = Paths.get("public").toAbsolutePath().normalize();

    // ===== Filled in from config/db.properties when the server starts =====
    static String dbUrl;
    static String dbUser;
    static String dbPassword;
    static int port;

    // ===========================================================
    // Settings
    // ===========================================================
    static void loadConfig() throws IOException {
        if (!Files.exists(CONFIG_FILE)) {
            throw new IOException("Missing " + CONFIG_FILE + ". Copy config/db.properties.example "
                    + "to config/db.properties and fill in your MySQL details.");
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
            props.load(in);
        }

        dbUrl = props.getProperty("db.url");
        dbUser = props.getProperty("db.user");
        if (dbUrl == null || dbUser == null) {
            throw new IOException("db.url and db.user must be set in " + CONFIG_FILE);
        }

        // an environment variable DB_PASSWORD (if set) wins over the file
        String fromEnvironment = System.getenv("DB_PASSWORD");
        dbPassword = fromEnvironment != null ? fromEnvironment : props.getProperty("db.password", "");

        port = Integer.parseInt(props.getProperty("server.port", "8080").trim());
    }

    // ===========================================================
    // SQL files
    // ===========================================================
    /** One query read from a .sql file, plus the inputs it needs. */
    static class Query {
        final String sql;
        final List<String> params;     // "name:type", type is i = integer, d = decimal, s = text

        Query(String sql, List<String> params) {
            this.sql = sql;
            this.params = params;
        }
    }

    /**
     * Reads sql/<folder>/<name>.sql. Lines starting with "--" are comments, except
     * a line like "-- params: customer:i" which lists the inputs for the ? marks.
     * Returns null when the file does not exist.
     */
    static Query loadQuery(String folder, String name) throws IOException {
        if (!name.matches("[A-Za-z0-9_]+")) {                // no slashes or dots: stay inside sql/<folder>
            return null;
        }
        Path file = SQL_DIR.resolve(folder).resolve(name + ".sql");
        if (!Files.isRegularFile(file)) {
            return null;
        }

        StringBuilder sql = new StringBuilder();
        List<String> params = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) {
                if (trimmed.startsWith("-- params:")) {
                    for (String p : trimmed.substring("-- params:".length()).trim().split("[\\s,]+")) {
                        if (!p.isEmpty()) params.add(p);
                    }
                }
            } else {
                sql.append(line).append("\n");
            }
        }
        return new Query(sql.toString(), params);
    }

    // ===========================================================
    // Start the server
    // ===========================================================
    public static void main(String[] args) throws Exception {
        try {
            loadConfig();
        } catch (IOException e) {
            System.out.println("Cannot start: " + e.getMessage());
            return;
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", BankServer::handleApi);
        server.createContext("/", BankServer::handleStatic);
        server.start();
        System.out.println("Bank server running. Open http://localhost:" + port);
    }

    // ===========================================================
    // /api/... requests
    // ===========================================================
    static void handleApi(HttpExchange ex) throws IOException {
        try {
            if (!ex.getRequestMethod().equals("GET")) {
                sendJson(ex, 405, error("Only GET requests are supported"));
                return;
            }

            String path = ex.getRequestURI().getPath();            // e.g. /api/customer
            String name = path.substring("/api/".length());        // e.g. customer
            Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());

            String body;
            if (name.equals("options")) {
                body = optionsJson();
            } else if (name.startsWith("report/")) {
                body = toJson(runReport(name.substring("report/".length()), query));
            } else {
                Query table = loadQuery("tables", name);           // sql/tables/<name>.sql
                if (table == null) {
                    sendJson(ex, 404, error("Unknown request: " + path));
                    return;
                }
                body = toJson(runQuery(table.sql, new ArrayList<>()));
            }
            sendJson(ex, 200, body);

        } catch (IllegalArgumentException e) {                      // bad or missing input
            sendJson(ex, 400, error(e.getMessage()));
        } catch (SQLException e) {                                  // MySQL problem
            e.printStackTrace();
            sendJson(ex, 500, error("Database error: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(ex, 500, error("Server error: " + e.getMessage()));
        }
    }

    static Result runReport(String number, Map<String, String> query) throws SQLException, IOException {
        Query report = number.matches("[0-9]+") ? loadQuery("reports", "report" + number) : null;
        if (report == null) {
            throw new IllegalArgumentException("Unknown report: " + number);
        }

        List<Object> values = new ArrayList<>();
        for (String spec : report.params) {
            String[] part = spec.split(":");                        // name and type
            String value = query.get(part[0]);
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Missing input: " + part[0]);
            }
            if (value.equals("all")) {
                value = "0";                                        // "All customers"
            }
            switch (part[1]) {
                case "i": values.add(Integer.valueOf(value)); break;
                case "d": values.add(new BigDecimal(value)); break;
                default:  values.add(value);
            }
        }
        return runQuery(report.sql, values);
    }

    static String optionsJson() throws SQLException, IOException {
        return "{\"customers\":" + optionList(runQuery(loadQuery("options", "customers").sql, new ArrayList<>()))
             + ",\"accounts\":" + optionList(runQuery(loadQuery("options", "accounts").sql, new ArrayList<>()))
             + ",\"branches\":" + optionList(runQuery(loadQuery("options", "branches").sql, new ArrayList<>())) + "}";
    }

    static String optionList(Result r) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < r.rows.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("{\"value\":").append(quote(r.rows.get(i).get(0)))
              .append(",\"text\":").append(quote(r.rows.get(i).get(1))).append("}");
        }
        return sb.append("]").toString();
    }

    // ===========================================================
    // Database
    // ===========================================================
    static class Result {
        final List<String> headers = new ArrayList<>();
        final List<List<String>> rows = new ArrayList<>();
    }

    /** Runs a SELECT (with ? values) and returns the column names and all rows as text. */
    static Result runQuery(String sql, List<Object> params) throws SQLException {
        try (Connection con = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int columns = meta.getColumnCount();

                Result result = new Result();
                for (int c = 1; c <= columns; c++) {
                    result.headers.add(meta.getColumnLabel(c));
                }
                while (rs.next()) {
                    List<String> row = new ArrayList<>();
                    for (int c = 1; c <= columns; c++) {
                        String value = rs.getString(c);
                        row.add(value == null ? "Null" : value);
                    }
                    result.rows.add(row);
                }
                return result;
            }
        }
    }

    // ===========================================================
    // JSON (written by hand so no library is needed)
    // ===========================================================
    static String toJson(Result r) {
        StringBuilder sb = new StringBuilder("{\"headers\":[");
        for (int i = 0; i < r.headers.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(quote(r.headers.get(i)));
        }
        sb.append("],\"rows\":[");
        for (int i = 0; i < r.rows.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("[");
            List<String> row = r.rows.get(i);
            for (int j = 0; j < row.size(); j++) {
                if (j > 0) sb.append(",");
                sb.append(quote(row.get(j)));
            }
            sb.append("]");
        }
        return sb.append("]}").toString();
    }

    static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:
                    if (ch < 0x20) sb.append(String.format("\\u%04x", (int) ch));
                    else sb.append(ch);
            }
        }
        return sb.append("\"").toString();
    }

    // ===========================================================
    // Web helpers
    // ===========================================================
    static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(key, value);
        }
        return map;
    }

    static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        send(ex, code, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    static void send(HttpExchange ex, int code, String type, byte[] bytes) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Serves index.html, styles.css and script.js from the "public" folder. */
    static void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";

        Path file = PUBLIC_DIR.resolve(path.substring(1)).normalize();
        if (!file.startsWith(PUBLIC_DIR) || !Files.isRegularFile(file)) {   // stay inside "public"
            send(ex, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }

        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                    : name.endsWith(".css")  ? "text/css; charset=utf-8"
                    : name.endsWith(".js")   ? "text/javascript; charset=utf-8"
                    : "application/octet-stream";
        send(ex, 200, type, Files.readAllBytes(file));
    }
}
