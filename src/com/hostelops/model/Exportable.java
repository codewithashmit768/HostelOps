package com.hostelops.model;

/** Objects that can be written to a CSV report (File I/O). */
public interface Exportable {

    String toCsvRow();

    /** Escapes a value for CSV. Static helper method inside an interface. */
    static String csv(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
