package com.hostelops.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Appends one line per important action to logs/activity.log (File I/O).
 * synchronized because several threads (web workers, escalation thread,
 * Swing) may log at the same time.
 */
public final class ActivityLogger {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static Path logFile = Path.of("logs/activity.log");

    private ActivityLogger() {
    }

    public static void init(String file) {
        logFile = Path.of(file);
        try {
            if (logFile.getParent() != null) {
                Files.createDirectories(logFile.getParent());
            }
        } catch (IOException e) {
            System.err.println("[Log] Cannot create log folder: " + e.getMessage());
        }
    }

    public static synchronized void log(String actor, String action) {
        String line = FMT.format(LocalDateTime.now()) + " | " + actor + " | " + action;
        try (BufferedWriter w = Files.newBufferedWriter(logFile,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(line);
            w.newLine();
        } catch (IOException e) {
            System.err.println("[Log] " + line + " (could not write: " + e.getMessage() + ")");
        }
    }

    /** Reads the last n lines (shown in the Swing console). */
    public static synchronized List<String> tail(int n) {
        try {
            if (!Files.exists(logFile)) {
                return new ArrayList<>();
            }
            List<String> all = Files.readAllLines(logFile);
            return new ArrayList<>(all.subList(Math.max(0, all.size() - n), all.size()));
        } catch (IOException e) {
            return List.of("Could not read log: " + e.getMessage());
        }
    }
}
