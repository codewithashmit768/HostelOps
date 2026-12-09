package com.hostelops.service;

import com.hostelops.model.Exportable;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Writes reports as CSV files that open in Excel (File I/O + generics). */
public class ExportService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final Path folder;

    public ExportService(String folder) {
        this.folder = Path.of(folder);
    }

    /** Builds the CSV text for any list of Exportable objects. */
    public <T extends Exportable> String toCsv(String header, List<T> rows) {
        StringBuilder sb = new StringBuilder(header).append('\n');
        for (T row : rows) {
            sb.append(row.toCsvRow()).append('\n');
        }
        return sb.toString();
    }

    /** Saves the CSV to exports/<name>_<timestamp>.csv and returns the path. */
    public <T extends Exportable> Path saveCsv(String name, String header, List<T> rows) throws IOException {
        Files.createDirectories(folder);
        Path file = folder.resolve(name + "_" + STAMP.format(LocalDateTime.now()) + ".csv");
        try (BufferedWriter w = Files.newBufferedWriter(file)) {
            w.write(toCsv(header, rows));
        }
        return file;
    }
}
