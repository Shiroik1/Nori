-- Define classroom assignments, teacher monitoring and study-event views.
USE nori;
-- Apply after 14_builtin_decks.sql with a schema administrator.
-- Class groups for staff monitoring.
CREATE TABLE IF NOT EXISTS study_classes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE
);
-- Staff-to-class assignments and their active status.
CREATE TABLE IF NOT EXISTS class_teachers (
    class_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    assigned BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY(class_id,teacher_id),
    FOREIGN KEY(class_id) REFERENCES study_classes(id),
    FOREIGN KEY(teacher_id) REFERENCES accounts(id)
);
-- Current class membership of each student.
CREATE TABLE IF NOT EXISTS class_students (
    student_id BIGINT PRIMARY KEY,
    class_id BIGINT NULL,
    FOREIGN KEY(student_id) REFERENCES accounts(id),
    FOREIGN KEY(class_id) REFERENCES study_classes(id)
);
-- Private staff notes associated with monitored students.
CREATE TABLE IF NOT EXISTS teacher_notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(2000) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(student_id) REFERENCES accounts(id),
    FOREIGN KEY(author_id) REFERENCES accounts(id)
);
-- Optional teacher-assigned tasks and completion state.
CREATE TABLE IF NOT EXISTS teacher_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(500) NOT NULL,
    due_date DATE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME,
    cancelled BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY(student_id) REFERENCES accounts(id),
    FOREIGN KEY(author_id) REFERENCES accounts(id)
);
-- Audit history of staff administrative actions.
CREATE TABLE IF NOT EXISTS staff_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    staff_id BIGINT NOT NULL,
    event_name VARCHAR(60) NOT NULL,
    target_id BIGINT,
    class_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(staff_id) REFERENCES accounts(id)
);

CREATE OR REPLACE SQL SECURITY INVOKER VIEW monitoring_scope AS
SELECT t.id staff_id,s.id student_id,m.class_id
FROM accounts t CROSS JOIN accounts s
LEFT JOIN class_students m ON m.student_id=s.id
WHERE t.role='STAFF' AND t.active AND s.role='STUDENT'
AND (t.is_system_admin OR EXISTS (
        SELECT 1 FROM class_teachers x WHERE x.teacher_id=t.id AND x.class_id=m.class_id AND x.assigned
    ));

CREATE OR REPLACE SQL SECURITY INVOKER VIEW study_events AS
SELECT p.student_id,p.completed_at event_time,'Study' kind,k.estimated_minutes minutes_estimate
FROM student_card_progress p JOIN cards k ON k.id=p.card_id JOIN activities a ON a.id=k.activity_id
WHERE a.activity_type='STUDY'
UNION ALL SELECT p.student_id,p.attempted_at,'Practice',k.estimated_minutes
FROM practice_attempts p JOIN cards k ON k.id=p.practice_card_id
UNION ALL SELECT student_id,submitted_at,'Assessment',15 FROM fundamentals_attempts
WHERE score IS NOT NULL AND submitted_at IS NOT NULL
UNION ALL SELECT f.student_id,r.reviewed_at,'Flashcard',0.50 FROM flashcard_reviews r
JOIN flashcards f ON f.id=r.flashcard_id;
