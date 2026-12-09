package com.hostelops.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.temporal.ChronoUnit;
import java.util.Properties;

/**
 * Reads config/app.properties (File I/O). Missing keys fall back to defaults,
 * so the program also starts without the file.
 */
public final class AppConfig {

    public static final String DEFAULT_FILE = "config/app.properties";

    private final Properties props = new Properties();

    private AppConfig() {
    }

    public static AppConfig load(Path file) {
        AppConfig config = new AppConfig();
        if (Files.exists(file)) {
            try (InputStream in = new FileInputStream(file.toFile())) {
                config.props.load(in);
                System.out.println("[Config] Loaded " + file.toAbsolutePath());
            } catch (IOException e) {
                System.err.println("[Config] Could not read " + file + ", using defaults: " + e.getMessage());
            }
        } else {
            System.out.println("[Config] " + file + " not found, using defaults");
        }
        return config;
    }

    /** Lets a command-line flag override a value in the file. */
    public void set(String key, String value) {
        props.setProperty(key, value);
    }

    private String get(String key, String def) {
        return props.getProperty(key, def).trim();
    }

    private int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public String dbUrl() {
        return get("db.url",
                "jdbc:mysql://localhost:3306/hostel_ops?createDatabaseIfNotExist=true&serverTimezone=Asia/Kolkata");
    }

    public String dbUser() { return get("db.user", "root"); }

    public String dbPassword() { return get("db.password", ""); }

    public boolean isDemoMode() { return Boolean.parseBoolean(get("app.demoMode", "false")); }

    public boolean allowDemoFallback() { return Boolean.parseBoolean(get("app.demoFallback", "true")); }

    public boolean seedDemoData() { return Boolean.parseBoolean(get("app.seedDemoData", "true")); }

    public int serverPort() { return getInt("server.port", 8080); }

    public String webRoot() { return get("server.webRoot", "web"); }

    public String schemaFile() { return get("db.schemaFile", "sql/schema.sql"); }

    public int escalationIntervalSeconds() { return getInt("escalation.intervalSeconds", 60); }

    public ChronoUnit slaUnit() {
        return "MINUTES".equalsIgnoreCase(get("escalation.slaUnit", "HOURS")) ? ChronoUnit.MINUTES : ChronoUnit.HOURS;
    }

    public String exportDir() { return get("app.exportDir", "exports"); }

    public String logFile() { return get("app.logFile", "logs/activity.log"); }
}
