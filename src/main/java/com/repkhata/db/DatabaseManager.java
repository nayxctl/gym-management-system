package com.repkhata.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.stream.Collectors;

/**
 * Manages MySQL JDBC connections and automatic schema initialization.
 */
public final class DatabaseManager {
    private static String host = "localhost";
    private static String port = "3306";
    private static String dbName = "repkhata";
    private static String user = "root";
    private static String password = "";

    private static volatile boolean connected = false;
    private static volatile String lastError = null;

    private DatabaseManager() {
    }

    public static void loadConfig() {
        Properties props = new Properties();
        try (InputStream in = DatabaseManager.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
                host = System.getProperty("repkhata.db.host", props.getProperty("db.host", host));
                port = System.getProperty("repkhata.db.port", props.getProperty("db.port", port));
                dbName = System.getProperty("repkhata.db.name", props.getProperty("db.name", dbName));
                user = System.getProperty("repkhata.db.user", props.getProperty("db.user", user));
                password = System.getProperty("repkhata.db.password", props.getProperty("db.password", password));
            }
        } catch (IOException e) {
            lastError = "Failed to load db.properties: " + e.getMessage();
        }
    }

    public static String getJdbcUrl(boolean includeDatabase) {
        String base = "jdbc:mysql://" + host + ":" + port + "/";
        String params = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        return includeDatabase ? base + dbName + params : base + params;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(getJdbcUrl(true), user, password);
    }

    /**
     * Ensures the database and tables exist. Never throws on startup so the UI can
     * display a clear status message if MySQL is not installed or running yet.
     */
    public static boolean initialize() {
        loadConfig();
        try (Connection serverConn = DriverManager.getConnection(getJdbcUrl(false), user, password);
             Statement stmt = serverConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + dbName + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            connected = false;
            lastError = e.getMessage();
            return false;
        }

        try (Connection conn = getConnection()) {
            runSchemaSql(conn);
            ensureColumnExists(conn, "trainers", "photo_path", "VARCHAR(255)");
            connected = true;
            lastError = null;
            return true;
        } catch (SQLException | IOException e) {
            connected = false;
            lastError = e.getMessage();
            return false;
        }
    }

    private static void ensureColumnExists(Connection conn, String table, String column, String definition) throws SQLException {
        try (var rs = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            if (!rs.next()) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + definition);
                }
            }
        }
    }

    private static void runSchemaSql(Connection conn) throws IOException, SQLException {
        String sql;
        try (InputStream in = DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql not found in resources");
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                sql = reader.lines().collect(Collectors.joining("\n"));
            }
        }

        String[] statements = sql.split(";");
        try (Statement stmt = conn.createStatement()) {
            for (String raw : statements) {
                String trimmed = raw.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }

    public static boolean isConnected() {
        return connected;
    }

    public static String getLastError() {
        return lastError;
    }

    public static String getDbSummary() {
        return user + "@" + host + ":" + port + "/" + dbName;
    }
}
