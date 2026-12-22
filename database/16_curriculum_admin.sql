-- Store curriculum revisions and assessment-bank audit records.
USE nori;
-- Apply after 15_teacher_monitoring.sql. Existing published lessons stay intact.
-- Saved lesson drafts and publication timestamps.
CREATE TABLE IF NOT EXISTS lesson_revisions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lesson_id BIGINT NOT NULL,
    staff_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    source_text MEDIUMTEXT NOT NULL,
    saved_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at DATETIME,
    FOREIGN KEY(lesson_id) REFERENCES lessons(id),
    FOREIGN KEY(staff_id) REFERENCES accounts(id),
    INDEX(lesson_id,id)
);

-- Previous question data retained for assessment-bank change history.
CREATE TABLE IF NOT EXISTS bank_changes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL,
    staff_id BIGINT NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    previous_text MEDIUMTEXT,
    previous_enabled BOOLEAN,
    FOREIGN KEY(question_id) REFERENCES lesson_assessment_bank(id),
    FOREIGN KEY(staff_id) REFERENCES accounts(id),
    INDEX(question_id,id)
);

-- Some installations only seeded N5 lessons 04–25.
INSERT INTO lessons(course_id,lesson_number,title)
WITH RECURSIVE slots(n) AS (
    SELECT 1 UNION ALL SELECT n+1 FROM slots WHERE n<25
)
SELECT c.id,s.n,CONCAT('Lesson ',LPAD(s.n,2,'0'))
FROM courses c CROSS JOIN slots s
LEFT JOIN lessons l ON l.course_id=c.id AND l.lesson_number=s.n
WHERE c.code='N5' AND l.id IS NULL;
