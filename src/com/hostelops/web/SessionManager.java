package com.hostelops.web;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Login sessions: random token (stored in a cookie) -> user id.
 * ConcurrentHashMap because many HTTP worker threads use it at once.
 */
public class SessionManager {

    public static final String COOKIE = "HOSTELOPS_SESSION";
    private static final Duration TIMEOUT = Duration.ofHours(8);

    private record Session(int userId, Instant expires) { }

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String create(int userId) {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(userId, Instant.now().plus(TIMEOUT)));
        return token;
    }

    /** Returns the user id, or null if the token is unknown or expired. */
    public Integer userId(String token) {
        if (token == null) {
            return null;
        }
        Session s = sessions.get(token);
        if (s == null) {
            return null;
        }
        if (Instant.now().isAfter(s.expires())) {
            sessions.remove(token);
            return null;
        }
        return s.userId();
    }

    public void destroy(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }
}
