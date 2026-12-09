package com.hostelops.util;

import com.hostelops.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Input validation used by both the web API and the Swing GUI.
 * Shows method overloading: require(...) and range(...) have several forms.
 */
public final class Validator {

    public static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    public static final Pattern PHONE = Pattern.compile("^[6-9]\\d{9}$");
    public static final Pattern ROOM = Pattern.compile("^[A-Za-z]?-?\\d{1,4}$");

    private Validator() {
    }

    /** Field must not be empty. */
    public static String require(String field, String value) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, capital(field) + " is required");
        }
        return value.trim();
    }

    /** Overload: also checks min and max length. */
    public static String require(String field, String value, int minLen, int maxLen) throws ValidationException {
        String v = require(field, value);
        if (v.length() < minLen || v.length() > maxLen) {
            throw new ValidationException(field,
                    capital(field) + " must be between " + minLen + " and " + maxLen + " characters");
        }
        return v;
    }

    /** Overload: also checks a regex pattern. */
    public static String require(String field, String value, Pattern pattern, String hint) throws ValidationException {
        String v = require(field, value);
        if (!pattern.matcher(v).matches()) {
            throw new ValidationException(field, "Invalid " + field + ": " + hint);
        }
        return v;
    }

    /** Parses an int and checks the range. */
    public static int range(String field, String value, int min, int max) throws ValidationException {
        try {
            return range(field, Integer.parseInt(require(field, value)), min, max);
        } catch (NumberFormatException e) {
            throw new ValidationException(field, capital(field) + " must be a number");
        }
    }

    /** Overload for an int that is already parsed. */
    public static int range(String field, int value, int min, int max) throws ValidationException {
        if (value < min || value > max) {
            throw new ValidationException(field, capital(field) + " must be between " + min + " and " + max);
        }
        return value;
    }

    /** Generic enum parsing with a friendly error message. */
    public static <E extends Enum<E>> E enumValue(String field, String value, Class<E> type) throws ValidationException {
        try {
            return Enum.valueOf(type, require(field, value).toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(field, "Invalid " + field + ": " + value);
        }
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
