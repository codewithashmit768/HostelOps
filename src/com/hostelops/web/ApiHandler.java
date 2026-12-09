package com.hostelops.web;

import com.hostelops.HostelApp;
import com.hostelops.exception.AccessDeniedException;
import com.hostelops.exception.HostelException;
import com.hostelops.exception.ValidationException;
import com.hostelops.model.Complaint;
import com.hostelops.model.LaundryBooking;
import com.hostelops.model.User;
import com.hostelops.model.enums.AnnouncementType;
import com.hostelops.model.enums.Category;
import com.hostelops.model.enums.ComplaintStatus;
import com.hostelops.model.enums.LaundrySlot;
import com.hostelops.model.enums.Priority;
import com.hostelops.model.enums.Role;
import com.hostelops.model.enums.ServiceType;
import com.hostelops.util.JsonWriter;
import com.hostelops.util.Validator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * REST-style JSON API used by the website. Every route is registered as
 * a lambda (functional interface RouteHandler). All exceptions are caught
 * in one place and turned into JSON error responses.
 */
public class ApiHandler implements HttpHandler {

    @FunctionalInterface
    interface RouteHandler {
        Object handle(Request req) throws Exception;
    }

    private record Route(String method, Pattern pattern, RouteHandler handler) { }

    /** Returned by a route that sends a file instead of JSON. */
    record FileResponse(String fileName, String contentType, byte[] body) { }

    private final List<Route> routes = new ArrayList<>();
    private final HostelApp app;
    private final SessionManager sessions;

    public ApiHandler(HostelApp app, SessionManager sessions) {
        this.app = app;
        this.sessions = sessions;
        registerRoutes();
    }

    private void get(String path, RouteHandler h) {
        routes.add(new Route("GET", Pattern.compile("^/api" + path + "$"), h));
    }

    private void post(String path, RouteHandler h) {
        routes.add(new Route("POST", Pattern.compile("^/api" + path + "$"), h));
    }

    // =================================================================
    private void registerRoutes() {
        // ---------- auth ----------
        get("/health", r -> Map.of("status", "UP", "storage", app.dao().describe()));
        post("/login", this::login);
        post("/register", r -> {
            User u = app.auth().registerStudent(r.param("name"), r.param("email"), r.param("password"),
                    r.param("phone"), r.param("roomNo"), r.param("block"));
            app.notifications().notify(u.getId(), "Welcome to HostelOps, " + u.getName() + "!");
            return u;
        });
        post("/logout", r -> {
            sessions.destroy(r.cookie(SessionManager.COOKIE));
            r.exchange().getResponseHeaders().add("Set-Cookie",
                    SessionManager.COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
            return Map.of("loggedOut", true);
        });
        get("/me", r -> {
            User u = r.user();
            Map<String, Object> m = new LinkedHashMap<>(u.toMap());
            m.put("permissions", u.getPermissions());
            m.put("unread", app.notifications().unread(u.getId()));
            m.put("storage", app.dao().describe());
            return m;
        });
        get("/meta", r -> meta());

        // ---------- dashboard ----------
        get("/dashboard", r -> app.reports().dashboard(r.user()));

        // ---------- complaints ----------
        get("/complaints", this::listComplaints);
        get("/complaints/queue", r -> {
            requireRole(r.user(), Role.WARDEN);
            return app.complaints().priorityQueue();
        });
        get("/complaints/export", r -> {
            requireRole(r.user(), Role.WARDEN);
            List<Complaint> all = app.complaints().list(r.user());
            String csv = app.export().toCsv(Complaint.CSV_HEADER, all);
            app.export().saveCsv("complaints", Complaint.CSV_HEADER, all);   // also keep a copy on disk
            return new FileResponse("complaints_report.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        });
        get("/complaints/(\\d+)", r -> {
            User u = r.user();
            Complaint c = app.complaints().get(u, r.pathId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("complaint", c);
            m.put("history", app.complaints().history(u, c.getId()));
            if (u.getRole() == Role.WARDEN) {
                m.put("suggestedStaff", app.complaints().suggestStaff(c.getCategory()).orElse(null));
            }
            return m;
        });
        post("/complaints", r -> app.complaints().raise(r.user(), r.param("title"), r.param("description"),
                r.param("category"), r.param("priority")));
        post("/complaints/(\\d+)/assign", r -> app.complaints().assign(r.user(), r.pathId(), r.intParam("staffId")));
        post("/complaints/(\\d+)/priority", r -> app.complaints().changePriority(r.user(), r.pathId(), r.param("priority")));
        post("/complaints/(\\d+)/status", r -> app.complaints().updateStatus(r.user(), r.pathId(),
                r.param("status"), r.param("note")));
        post("/complaints/(\\d+)/feedback", r -> app.complaints().submitFeedback(r.user(), r.pathId(),
                r.param("rating"), r.param("comment")));
        post("/complaints/(\\d+)/reopen", r -> app.complaints().reopen(r.user(), r.pathId(), r.param("reason")));

        // ---------- staff ----------
        get("/staff", r -> {
            requireRole(r.user(), Role.WARDEN);
            return app.reports().dashboard(r.user()).get("staffWorkload");
        });
        post("/staff", r -> {
            requireRole(r.user(), Role.WARDEN);
            return app.auth().createStaff(r.param("name"), r.param("email"), r.param("password"), r.param("phone"),
                    Validator.enumValue("specialization", r.param("specialization"), Category.class));
        });

        // ---------- announcements ----------
        get("/announcements", r -> {
            r.user();
            return app.announcements().recent(50);
        });
        post("/announcements", r -> app.announcements().post(r.user(), r.param("title"), r.param("message"),
                r.param("type"), r.flag("pinned")));
        post("/announcements/(\\d+)/delete", r -> {
            app.announcements().delete(r.user(), r.pathId());
            return Map.of("deleted", true);
        });

        // ---------- laundry ----------
        get("/laundry/week", r -> app.bookings().week(r.user(), dateParam(r, "date", LocalDate.now())));
        get("/laundry/mine", r -> app.bookings().mine(r.user()));
        get("/laundry/all", r -> {
            requireRole(r.user(), Role.WARDEN);
            LocalDate from = dateParam(r, "from", LocalDate.now().minusDays(7));
            LocalDate to = dateParam(r, "to", LocalDate.now().plusDays(14));
            return app.bookings().between(from, to);
        });
        get("/laundry/export", r -> {
            requireRole(r.user(), Role.WARDEN);
            List<LaundryBooking> all = app.bookings().all();
            String csv = app.export().toCsv(LaundryBooking.CSV_HEADER, all);
            return new FileResponse("laundry_report.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        });
        post("/laundry", r -> app.bookings().book(r.user(), r.param("date"), r.param("slot"), r.param("serviceType")));
        post("/laundry/(\\d+)/cancel", r -> app.bookings().cancel(r.user(), r.pathId()));
        post("/laundry/(\\d+)/status", r -> app.bookings().updateStatus(r.user(), r.pathId(), r.param("status")));

        // ---------- notifications ----------
        get("/notifications", r -> {
            int id = r.user().getId();
            return Map.of("items", app.notifications().list(id), "unread", app.notifications().unread(id));
        });
        post("/notifications/read", r -> {
            app.notifications().markAllRead(r.user().getId());
            return Map.of("unread", 0);
        });
    }

    // =================================================================

    private Object login(Request r) throws HostelException {
        User u = app.auth().login(r.param("email"), r.param("password"));
        String token = sessions.create(u.getId());
        r.exchange().getResponseHeaders().add("Set-Cookie",
                SessionManager.COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax");
        return u;
    }

    private Object listComplaints(Request r) throws HostelException {
        User u = r.user();
        String s = r.param("status");
        String c = r.param("category");
        ComplaintStatus status = (s == null || s.isBlank()) ? null : Validator.enumValue("status", s, ComplaintStatus.class);
        Category category = (c == null || c.isBlank()) ? null : Validator.enumValue("category", c, Category.class);
        List<Complaint> list = app.complaints().list(u, status, category);
        String q = r.param("q");
        if (q != null && !q.isBlank()) {
            String needle = q.toLowerCase();
            list = list.stream().filter(x -> x.getTitle().toLowerCase().contains(needle)
                    || x.getRoomNo().toLowerCase().contains(needle)
                    || String.valueOf(x.getId()).equals(needle)
                    || (x.getStudentName() != null && x.getStudentName().toLowerCase().contains(needle)))
                    .collect(Collectors.toList());
        }
        return list;
    }

    private Map<String, Object> meta() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("categories", Arrays.stream(Category.values())
                .map(c -> Map.of("value", c.name(), "label", c.getLabel())).collect(Collectors.toList()));
        m.put("priorities", Arrays.stream(Priority.values())
                .map(p -> Map.of("value", p.name(), "slaHours", p.getSlaHours())).collect(Collectors.toList()));
        m.put("statuses", Arrays.stream(ComplaintStatus.values()).map(Enum::name).collect(Collectors.toList()));
        m.put("slots", Arrays.stream(LaundrySlot.values())
                .map(s -> Map.of("value", s.name(), "label", s.getLabel())).collect(Collectors.toList()));
        m.put("serviceTypes", Arrays.stream(ServiceType.values())
                .map(s -> Map.of("value", s.name(), "label", s.getLabel())).collect(Collectors.toList()));
        m.put("announcementTypes", Arrays.stream(AnnouncementType.values()).map(Enum::name).collect(Collectors.toList()));
        m.put("slotCapacity", LaundrySlot.CAPACITY);
        return m;
    }

    private static void requireRole(User u, Role role) throws AccessDeniedException {
        if (u.getRole() != role) {
            throw new AccessDeniedException("This action needs the " + role.getLabel() + " role");
        }
    }

    private static LocalDate dateParam(Request r, String name, LocalDate def) throws ValidationException {
        String v = r.param(name);
        if (v == null || v.isBlank()) {
            return def;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            throw new ValidationException(name, "Date must be YYYY-MM-DD");
        }
    }

    // =================================================================

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try {
            for (Route route : routes) {
                Matcher m = route.pattern().matcher(path);
                if (m.matches() && route.method().equals(method)) {
                    Integer uid = sessions.userId(Request.cookie(ex, SessionManager.COOKIE));
                    User user = uid == null ? null : app.dao().users().findById(uid).orElse(null);
                    Object result = route.handler().handle(new Request(ex, m, user));
                    if (result instanceof FileResponse f) {
                        sendFile(ex, f);
                    } else {
                        send(ex, 200, Map.of("ok", true, "data", result == null ? Map.of() : result));
                    }
                    return;
                }
            }
            send(ex, 404, error("No API route for " + method + " " + path, null));
        } catch (ValidationException e) {
            send(ex, e.getStatusCode(), error(e.getMessage(), e.getField()));
        } catch (HostelException e) {               // all user-defined exceptions
            send(ex, e.getStatusCode(), error(e.getMessage(), null));
        } catch (Exception e) {                     // anything unexpected (e.g. DB down)
            System.err.println("[API] " + method + " " + path + " failed: " + e);
            e.printStackTrace();
            send(ex, 500, error("Server error: " + e.getMessage(), null));
        }
    }

    private static Map<String, Object> error(String message, String field) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("error", message);
        m.put("field", field);
        return m;
    }

    private static void send(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = JsonWriter.toJson(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendFile(HttpExchange ex, FileResponse f) throws IOException {
        ex.getResponseHeaders().set("Content-Type", f.contentType() + "; charset=utf-8");
        ex.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + f.fileName() + "\"");
        ex.sendResponseHeaders(200, f.body().length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(f.body());
        }
    }
}
