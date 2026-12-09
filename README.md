# HostelOps – Hostel Operations & Service Management System

A Core Java project (no frameworks) that replaces WhatsApp and verbal hostel requests with one platform.
It has three types of user:

| Student | Warden / Supervisor | Maintenance Staff |
|---|---|---|
| Register / log in | See all complaints | See assigned tasks |
| Raise complaints (room auto-filled) | Assign staff (smart suggestion) | Accept and start a task |
| Track status with a timeline | Set priority, reject or close | Mark resolved with remarks |
| Rate work 1–5 or reopen | Priority queue + auto-escalation alerts | Get overdue alerts |
| Book laundry slots (self wash / pickup & delivery) | Post water / power outage announcements | View announcements |
| Get notifications and announcements | Reports, staff workload, CSV export | |

There are **two front ends on the same Java backend and the same MySQL database**:

1. **Website** (HTML/CSS/JS) served by the JDK's built-in HTTP server, for students, staff and the warden.
2. **Swing desktop console** for the warden. This covers the *JavaFX / Swing GUI* rubric criterion.

A complaint raised on the website shows up in the Swing console on its next auto-refresh (every 15 seconds).

---

## 1. How to run

### Requirements
- JDK 17 or newer (`java -version`)
- MySQL 8 (or XAMPP / WAMP MySQL)
- MySQL Connector/J jar, which goes in `lib/` (see `lib/PUT_MYSQL_CONNECTOR_HERE.txt`)

### Steps
1. Open `config/app.properties` and set `db.user` and `db.password` to your MySQL login.
2. Start MySQL. You do **not** need to create the database by hand: on first start the app creates
   `hostel_ops`, runs `sql/schema.sql` and adds demo data.
   (To create it manually instead, run `mysql -u root -p < sql/schema.sql`.)
3. Run:
   - Windows: double-click `run.bat`
   - Linux / macOS: `./run.sh`
4. Open **http://localhost:8080** in the browser. The Swing warden console opens in its own window.

| Command | What starts |
|---|---|
| `run.bat` / `./run.sh` | website + Swing console |
| `run.bat web` | website only |
| `run.bat swing` | Swing console only |
| `run.bat --demo` | no MySQL needed, data is kept in memory (handy if MySQL breaks on demo day) |

If MySQL cannot be reached, the app prints the reason and falls back to in-memory demo mode
(`app.demoFallback=true`). The sidebar shows which storage is in use.

**IntelliJ / Eclipse:** open the folder as a project, mark `src` as the source root, add the connector jar from
`lib/` as a library, and run `com.hostelops.Main`. The working directory must be the project folder so that
`web/`, `sql/` and `config/` can be found.

### Demo accounts (password for all: `password123`)
| Role | Email |
|---|---|
| Student | student@hostel.edu (also priya@, rahul@, sneha@, karthik@) |
| Warden | warden@hostel.edu |
| Staff | raju@ (plumbing), suresh@ (electrical), lakshmi@ (cleaning), imran@ (internet), gopal@ (furniture) |

**Tip for the demo:** set `escalation.slaUnit=MINUTES` in `config/app.properties`. An URGENT complaint then
auto-escalates after 4 minutes instead of 4 hours, so you can show the background thread working live.

---

## 2. Architecture

```
 Presentation   web/ (index.html, app.html, css, js)          gui/ (Swing WardenConsole)
                        |  HTTP + JSON                               |  direct method calls
 Application    web/ (WebServer, ApiHandler, SessionManager)          |
                service/ (ComplaintService, BookingService, AuthService, ReportService,
                          AnnouncementService, NotificationService, EscalationService [thread],
                          ExportService, DataSeeder)
                        |  DAO interfaces (Repository<T>)
 Data           dao/jdbc/ (JDBC + PreparedStatement)      dao/memory/ (in-memory demo)
                        |
                MySQL: users, complaints, complaint_updates, laundry_bookings, announcements, notifications
```

### Folder structure
```
HostelOps/
├── src/com/hostelops/
│   ├── Main.java, HostelApp.java        entry point, wiring of all services
│   ├── config/AppConfig.java            reads config/app.properties
│   ├── model/                           User (abstract) → Student, Warden, MaintenanceStaff
│   │                                    ServiceRequest (abstract) → Complaint, LaundryBooking
│   │                                    Announcement, Notification, ComplaintUpdate
│   │                                    interfaces: Identifiable, JsonSerializable, Exportable
│   ├── model/enums/                     Role, Priority (with SLA), ComplaintStatus (rules), Category, ...
│   ├── exception/                       HostelException + 6 user-defined exceptions
│   ├── dao/                             Repository<T>, DAO interfaces, DaoFactory (abstract factory)
│   │   ├── jdbc/                        DBConnection (singleton), JdbcDao<T> base, 5 JDBC DAOs
│   │   └── memory/                      InMemoryRepository<T>, MemoryDaoFactory
│   ├── service/                         business rules
│   ├── web/                             HTTP server, JSON API, sessions, static files
│   ├── gui/                             Swing console: WardenConsole, LoginDialog, StatCard, charts
│   └── util/                            Validator, PasswordUtil, JsonWriter, ActivityLogger
├── web/                                 website (HTML, CSS, JS)
├── sql/schema.sql                       tables, keys, view, sample queries
├── config/app.properties                DB login, port, escalation settings
├── docs/screenshots/                    screenshots for the report
├── lib/                                 put mysql-connector-j-x.x.x.jar here
├── run.bat, run.sh
```

---

## 3. Rubric mapping (where to point the examiner)

| Criterion | Where it is shown |
|---|---|
| **Problem analysis & design (6)** | This README (problem, users, modules, architecture), `sql/schema.sql` (ER design), status rules in `ComplaintStatus.canMoveTo()` |
| **OOP & core concepts (8)** | see the table in section 4 |
| **JavaFX / Swing GUI (6)** | `gui/WardenConsole.java`: sidebar navigation (CardLayout), JTables with a custom renderer (`PillRenderer`), forms, dialogs, validation messages (JOptionPane), custom-painted `StatCard` and `BarChartPanel`, SwingWorker refresh, auto-refresh Timer. `gui/LoginDialog.java`: login with error feedback |
| **JDBC & database (6)** | `dao/jdbc/*`: `DBConnection` (singleton, try-with-resources), `JdbcDao<T>` (PreparedStatement for every query, generated keys), JOINs in `JdbcComplaintDao`, GROUP BY reports, 6 tables with PK/FK/UNIQUE/CHECK/INDEX, `staff_workload` VIEW, schema auto-run |
| **Advanced Java & exceptions (4)** | Collections, generics, enums, File I/O, multithreading, lambdas/streams, 7 user-defined exceptions, see section 4 |
| **Teamwork (3)** | suggested module split in section 7 |
| **Presentation (3)** | demo script in section 8 |
| **Report (4)** | sections 2–6 plus `docs/screenshots/` |

---

## 4. Java concepts and where they are used

| Concept | File(s) |
|---|---|
| Classes, objects, constructors, constructor chaining (`super(...)`) | `model/Student.java`, `model/Complaint.java` |
| Encapsulation (private fields + getters/setters) | all `model/` classes |
| Access modifiers (private / protected / public) | `User` (protected constructors), `JdbcDao` (protected helpers) |
| `static` and `final` | `PasswordUtil` (final class, static methods), `Complaint.BY_URGENCY`, `LaundrySlot.CAPACITY`, `Complaint.slaUnit` |
| Method overloading | `Validator.require(...)` ×3, `Validator.range(...)` ×2, `ComplaintService.list(...)` ×3, `NotificationService.notify(...)` ×2 |
| Inheritance | `User` → `Student / Warden / MaintenanceStaff`; `ServiceRequest` → `Complaint / LaundryBooking`; `HostelException` → 6 subclasses |
| Method overriding + runtime polymorphism | `getRole()`, `getPermissions()`, `getSubtitle()`, `toMap()`, `getDueAt()`, `isOpen()` |
| Abstract classes | `User`, `ServiceRequest` (template method `isOverdue()`), `JdbcDao<T>`, `DaoFactory` |
| Interfaces (incl. default & static methods) | `Repository<T>` (default `exists()`/`count()`), `Exportable` (static `csv()`), `Identifiable`, `JsonSerializable` |
| Packages | `model`, `dao`, `service`, `web`, `gui`, `util`, `exception`, `config` |
| Enums with fields, methods and rules | `Priority` (SLA hours, `next()`), `ComplaintStatus` (`canMoveTo()`), `LaundrySlot` |
| Generics | `Repository<T extends Identifiable>`, `InMemoryRepository<T>`, `JdbcDao<T>`, `Validator.enumValue(Class<E>)`, `ExportService.toCsv(List<T extends Exportable>)` |
| Collections | `PriorityQueue` (warden work queue), `HashMap` (staff workload), `EnumMap` (status counts), `ConcurrentHashMap` (sessions), `ArrayList`, `LinkedHashMap`, `CopyOnWriteArrayList` |
| Lambdas, streams, functional interfaces | `MemoryDaoFactory`, `ReportService`, `ApiHandler.RouteHandler` routes |
| Multithreading | `EscalationService` (ScheduledExecutorService background thread), `WebServer` (thread pool), `synchronized` booking and complaint updates (prevents double booking), SwingWorker |
| File I/O | `AppConfig` (reads properties), `ActivityLogger` (appends to `logs/activity.log`), `ExportService` (writes CSV), `DBConnection.runSchema()` (reads schema.sql), `StaticFileHandler` |
| User-defined exceptions | `ValidationException`, `AuthenticationException`, `AccessDeniedException`, `NotFoundException`, `SlotUnavailableException`, `InvalidStatusTransitionException`, `DataAccessException` (wraps SQLException, exception chaining) |
| Built-in exception handling | try-with-resources for every JDBC call, `NumberFormatException`, `DateTimeParseException`, `IOException`, central handler in `ApiHandler.handle()` |
| Security basics | salted SHA-256 password hashing, HttpOnly session cookie, role checks in every service method, HTML escaping in JS, path-traversal check in `StaticFileHandler` |

---

## 5. Database design

| Table | Key columns | Relationships |
|---|---|---|
| `users` | id, email (UNIQUE), password_hash, role ENUM, room_no, block, specialization | one table for all roles |
| `complaints` | id, title, category, priority, status, room_no, escalated, rating (CHECK 1–5), timestamps | `student_id` → users (CASCADE), `assigned_to` → users (SET NULL) |
| `complaint_updates` | id, status, note, created_at | `complaint_id` → complaints (CASCADE), `updated_by` → users |
| `laundry_bookings` | id, booking_date, slot, service_type, status | `student_id` → users; index on (booking_date, slot) |
| `announcements` | id, title, message, type, pinned | `posted_by` → users |
| `notifications` | id, message, is_read | `user_id` → users |
| VIEW `staff_workload` | active and completed tasks per staff member | users LEFT JOIN complaints |

Complaint life cycle: `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED` (warden can also `REJECTED`;
the student can reopen `RESOLVED → IN_PROGRESS`). Any other move throws `InvalidStatusTransitionException`.

**Auto-escalation:** the background thread checks every 30 s. A complaint older than its SLA
(URGENT 4h, HIGH 24h, MEDIUM 48h, LOW 72h) is escalated one priority level, logged in its history,
and the warden and the assigned staff member are notified.

**Laundry rules:** 5 slots a day × 3 machines; no past slots; at most 14 days ahead; at most 3 upcoming
bookings per student; no duplicate slot. Booking is `synchronized`, so two students cannot take the last
machine at the same moment.

---

## 6. Test cases (all checked)

| # | Scenario | Expected result |
|---|---|---|
| 1 | Login with wrong password | "Invalid email or password" |
| 2 | Complaint title of 3 characters | ValidationException, title field highlighted |
| 3 | Student raises a valid complaint | Saved as OPEN, warden notified, history entry created |
| 4 | Student calls the assign API | AccessDeniedException (403) |
| 5 | Warden opens a Furniture complaint | Furniture staff with the lowest workload suggested |
| 6 | Staff marks ASSIGNED as RESOLVED directly | InvalidStatusTransitionException |
| 7 | Staff resolves without remarks | "Resolution remarks is required" |
| 8 | Student rates 9/5 | "Rating must be between 1 and 5" |
| 9 | Student rates 5/5 after resolution | Status CLOSED, staff notified |
| 10 | Staff opens another staff member's task | "You cannot view this complaint" |
| 11 | Book a slot where all 3 machines are taken | SlotUnavailableException |
| 12 | Book a slot in the past | "This slot has already started or is in the past" |
| 13 | HIGH complaint older than 24 h | Escalated to URGENT by the background thread |
| 14 | API call without logging in | 401 "Please log in again" |
| 15 | Browser requests `/../config/app.properties` | 404 (path traversal blocked) |
| 16 | MySQL stopped | App starts in in-memory demo mode with a clear message |

---

## 7. Suggested team split (4 members)

| Member | Owns | Explains in the viva |
|---|---|---|
| 1 | `model/`, `model/enums/`, `exception/` | OOP: inheritance, polymorphism, abstract classes, interfaces, enums, custom exceptions |
| 2 | `dao/`, `sql/schema.sql`, `config/` | JDBC, PreparedStatement, JOIN / GROUP BY, keys and relationships, DAO + factory pattern |
| 3 | `service/` (incl. escalation thread), `util/` | business rules, collections (PriorityQueue, HashMap), multithreading, File I/O |
| 4 | `gui/` (Swing) and `web/` (website + API) | event handling, JTable, validation, navigation, HTTP server |

---

## 8. Demo script (about 10 minutes)

1. Log in as the **student** and raise a complaint (pick a category and priority). Show the validation message for a short title.
2. Switch to the **Swing console** and click Refresh: the complaint appears. Open the Priority queue tab and point out the PriorityQueue order.
3. On the website as the **warden**, open the complaint and assign the suggested staff member.
4. Log in as **staff** (e.g. gopal@hostel.edu): Accept & start, then mark resolved with remarks.
5. Back as the **student**: the bell shows notifications. Rate the work, and the status becomes CLOSED with a full timeline.
6. Laundry: book a green slot, then show the error when trying a full (dark) slot.
7. Warden: post a water-outage announcement, then open Reports and Export CSV. Show `exports/` and `logs/activity.log` (File I/O).
8. Show auto-escalation: complaints marked "Esc" in red, and their history says "Auto-escalated…".
