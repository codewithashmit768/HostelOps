package com.hostelops.dao.jdbc;

import com.hostelops.config.AppConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton that knows how to open JDBC connections to MySQL.
 * Every DAO call opens a connection with try-with-resources so it is
 * always closed, even when an exception happens.
 */
public final class DBConnection {

    private static DBConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private final String schemaFile;

    private DBConnection(AppConfig config) {
        this.url = config.dbUrl();
        this.user = config.dbUser();
        this.password = config.dbPassword();
        this.schemaFile = config.schemaFile();
    }

    public static synchronized DBConnection init(AppConfig config) {
        if (instance == null) {
            instance = new DBConnection(config);
        }
        return instance;
    }

    public static DBConnection getInstance() {
        if (instance == null) {
            throw new IllegalStateException("DBConnection.init() was not called");
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Loads the driver, connects once and creates tables if needed. */
    public void testConnection() throws SQLException, ClassNotFoundException, IOException {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection con = getConnection()) {
            System.out.println("[DB] Connected to " + con.getMetaData().getDatabaseProductName()
                    + " " + con.getMetaData().getDatabaseProductVersion());
            if (!tableExists(con, "users")) {
                runSchema(con);
            }
        }
    }

    private boolean tableExists(Connection con, String table) throws SQLException {
        try (ResultSet rs = con.getMetaData().getTables(con.getCatalog(), null, table, null)) {
            return rs.next();
        }
    }

    /** Executes sql/schema.sql statement by statement (File I/O + JDBC). */
    private void runSchema(Connection con) throws IOException, SQLException {
        Path path = Path.of(schemaFile);
        if (!Files.exists(path)) {
            throw new IOException("Schema file not found: " + path.toAbsolutePath());
        }
        System.out.println("[DB] Tables not found, running " + path);
        String sql = Files.readString(path);
        // remove "-- comments" before splitting on ';'
        StringBuilder clean = new StringBuilder();
        for (String line : sql.split("\\R")) {
            String t = line.trim();
            if (!t.startsWith("--")) {
                clean.append(line).append('\n');
            }
        }
        try (Statement st = con.createStatement()) {
            for (String stmt : clean.toString().split(";")) {
                String s = stmt.trim();
                String upper = s.toUpperCase();
                if (s.isEmpty() || upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
                    continue;
                }
                st.execute(s);
            }
        }
        System.out.println("[DB] Schema created");
    }
}
