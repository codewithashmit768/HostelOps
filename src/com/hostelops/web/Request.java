package com.hostelops.web;

import com.hostelops.exception.AuthenticationException;
import com.hostelops.exception.ValidationException;
import com.hostelops.model.User;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

/** Wraps one HTTP request: path parameters, query string, form body, user. */
public class Request {

    private final HttpExchange exchange;
    private final Matcher pathMatch;
    private final Map<String, String> query;
    private final Map<String, String> form;
    private final User user;

    public Request(HttpExchange exchange, Matcher pathMatch, User user) throws IOException {
        this.exchange = exchange;
        this.pathMatch = pathMatch;
        this.user = user;
        this.query = parse(exchange.getRequestURI().getRawQuery());
        if ("POST".equals(exchange.getRequestMethod())) {
            try (InputStream in = exchange.getRequestBody()) {
                byte[] body = in.readNBytes(1_000_000);   // 1 MB limit
                this.form = parse(new String(body, StandardCharsets.UTF_8));
            }
        } else {
            this.form = Map.of();
        }
    }

    /** Parses "a=1&b=two" into a map (URL decoded). */
    static Map<String, String> parse(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            map.put(URLDecoder.decode(key, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return map;
    }

    /** Form field first, then query string. Null when missing. */
    public String param(String name) {
        String v = form.get(name);
        return v != null ? v : query.get(name);
    }

    public boolean flag(String name) {
        String v = param(name);
        return "true".equalsIgnoreCase(v) || "on".equalsIgnoreCase(v) || "1".equals(v);
    }

    public int intParam(String name) throws ValidationException {
        try {
            return Integer.parseInt(param(name));
        } catch (NumberFormatException e) {
            throw new ValidationException(name, "Please choose a valid " + name);
        }
    }

    /** Number captured by a (\d+) group in the route pattern. */
    public int pathId() {
        return Integer.parseInt(pathMatch.group(1));
    }

    /** The logged-in user; throws if there is no valid session. */
    public User user() throws AuthenticationException {
        if (user == null) {
            throw new AuthenticationException("Please log in again");
        }
        return user;
    }

    public User userOrNull() {
        return user;
    }

    public String cookie(String name) {
        return cookie(exchange, name);
    }

    static String cookie(HttpExchange ex, String name) {
        List<String> headers = ex.getRequestHeaders().get("Cookie");
        if (headers == null) {
            return null;
        }
        for (String header : headers) {
            for (String part : header.split(";")) {
                String[] kv = part.trim().split("=", 2);
                if (kv.length == 2 && kv[0].equals(name)) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    public HttpExchange exchange() {
        return exchange;
    }
}
