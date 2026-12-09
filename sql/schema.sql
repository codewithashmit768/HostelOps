-- =====================================================================
--  Hostel Operations & Service Management System  -  MySQL schema
--  Run once:   mysql -u root -p < sql/schema.sql
--  (The Java app also runs this automatically if the tables are missing,
--   and fills demo data on first start.)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS hostel_ops;
USE hostel_ops;

-- ---------------------------------------------------------------------
-- 1. USERS  (students, warden, maintenance staff in one table;
--            the "role" column decides which Java subclass is created)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    email           VARCHAR(120) NOT NULL UNIQUE,
    password_hash   VARCHAR(200) NOT NULL,
    phone           VARCHAR(15),
    role            ENUM('STUDENT','WARDEN','STAFF') NOT NULL,
    room_no         VARCHAR(10),
    block           VARCHAR(10),
    specialization  ENUM('PLUMBING','ELECTRICAL','CLEANING','WATER_SUPPLY','INTERNET','FURNITURE','MESS','OTHER'),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_role (role)
);

-- ---------------------------------------------------------------------
-- 2. COMPLAINTS  (student -> complaint is 1:N, staff -> complaint is 1:N)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS complaints (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    student_id   INT NOT NULL,
    title        VARCHAR(120) NOT NULL,
    description  TEXT NOT NULL,
    category     ENUM('PLUMBING','ELECTRICAL','CLEANING','WATER_SUPPLY','INTERNET','FURNITURE','MESS','OTHER') NOT NULL,
    priority     ENUM('LOW','MEDIUM','HIGH','URGENT') NOT NULL DEFAULT 'MEDIUM',
    status       ENUM('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED','REJECTED') NOT NULL DEFAULT 'OPEN',
    room_no      VARCHAR(10) NOT NULL,
    assigned_to  INT NULL,
    escalated    BOOLEAN NOT NULL DEFAULT FALSE,
    remarks      VARCHAR(500),
    rating       TINYINT NULL CHECK (rating BETWEEN 1 AND 5),
    feedback     VARCHAR(500),
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at  DATETIME NULL,
    CONSTRAINT fk_complaint_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_complaint_staff   FOREIGN KEY (assigned_to) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_complaint_status (status),
    INDEX idx_complaint_assignee (assigned_to)
);

-- ---------------------------------------------------------------------
-- 3. COMPLAINT_UPDATES  (history / timeline of each complaint, 1:N)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS complaint_updates (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    complaint_id  INT NOT NULL,
    status        ENUM('OPEN','ASSIGNED','IN_PROGRESS','RESOLVED','CLOSED','REJECTED') NOT NULL,
    note          VARCHAR(500),
    updated_by    INT NULL,            -- NULL = system (auto-escalation)
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_update_complaint FOREIGN KEY (complaint_id) REFERENCES complaints(id) ON DELETE CASCADE,
    CONSTRAINT fk_update_user      FOREIGN KEY (updated_by)   REFERENCES users(id) ON DELETE SET NULL
);

-- ---------------------------------------------------------------------
-- 4. LAUNDRY_BOOKINGS
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS laundry_bookings (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    student_id    INT NOT NULL,
    booking_date  DATE NOT NULL,
    slot          ENUM('S06_09','S09_12','S12_15','S15_18','S18_21') NOT NULL,
    service_type  ENUM('SELF_WASH','PICKUP_DELIVERY') NOT NULL DEFAULT 'SELF_WASH',
    status        ENUM('BOOKED','PICKED_UP','DELIVERED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'BOOKED',
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_booking_slot (booking_date, slot)
);

-- ---------------------------------------------------------------------
-- 5. ANNOUNCEMENTS  (water / power outage notices etc.)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS announcements (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(150) NOT NULL,
    message     TEXT NOT NULL,
    type        ENUM('GENERAL','WATER_OUTAGE','POWER_OUTAGE','MAINTENANCE','MESS','EVENT') NOT NULL DEFAULT 'GENERAL',
    posted_by   INT NOT NULL,
    pinned      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_announcement_user FOREIGN KEY (posted_by) REFERENCES users(id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------
-- 6. NOTIFICATIONS  (per-user alerts shown under the bell icon)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    message     VARCHAR(300) NOT NULL,
    is_read     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notification_user (user_id, is_read)
);

-- ---------------------------------------------------------------------
-- VIEW used for reports: workload of each maintenance staff member
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW staff_workload AS
SELECT  u.id, u.name, u.specialization,
        SUM(CASE WHEN c.status IN ('ASSIGNED','IN_PROGRESS') THEN 1 ELSE 0 END) AS active_tasks,
        SUM(CASE WHEN c.status IN ('RESOLVED','CLOSED') THEN 1 ELSE 0 END)      AS completed_tasks
FROM users u
LEFT JOIN complaints c ON c.assigned_to = u.id
WHERE u.role = 'STAFF'
GROUP BY u.id, u.name, u.specialization;

-- ---------------------------------------------------------------------
-- Useful queries for the viva / report
-- ---------------------------------------------------------------------
-- Pending complaints by category:
--   SELECT category, COUNT(*) FROM complaints WHERE status IN ('OPEN','ASSIGNED','IN_PROGRESS') GROUP BY category;
-- Average resolution time in hours:
--   SELECT AVG(TIMESTAMPDIFF(HOUR, created_at, resolved_at)) FROM complaints WHERE resolved_at IS NOT NULL;
-- Staff workload:
--   SELECT * FROM staff_workload ORDER BY active_tasks DESC;
