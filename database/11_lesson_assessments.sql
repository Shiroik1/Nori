-- Define assessment banks, saved question snapshots and related constraints.
-- Run after 08_learning_content.sql and 09_fundamentals.sql, on nori.
-- Keep the original fundamentals_attempts and fundamentals_answers tables.
-- Their records now serve the shared lesson assessment engine for any course.
-- Editable assessment question pool per lesson.
CREATE TABLE IF NOT EXISTS lesson_assessment_bank (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    lesson_id BIGINT NOT NULL,
    source_practice_card_id BIGINT NULL UNIQUE,
    prompt TEXT NOT NULL,
    option_a VARCHAR(500) NOT NULL,
    option_b VARCHAR(500) NOT NULL,
    option_c VARCHAR(500) NOT NULL,
    option_d VARCHAR(500) NOT NULL,
    correct_no INT NOT NULL,
    explanation TEXT,
    passage TEXT,
    audio_path VARCHAR(255),
    transcript TEXT,
    translation TEXT,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY(lesson_id) REFERENCES lessons(id),
    CHECK(correct_no BETWEEN 1 AND 4)
);

-- Existing attempts retain their original prompts, choices and grading keys.
-- New attempts additionally snapshot explanatory and supporting content.
-- Supporting material retained with each historical assessment question.
CREATE TABLE IF NOT EXISTS lesson_assessment_snapshot_details (
    attempt_id BIGINT NOT NULL,
    position_no INT NOT NULL,
    bank_question_id BIGINT NOT NULL,
    explanation TEXT,
    passage TEXT,
    audio_path VARCHAR(255),
    transcript TEXT,
    translation TEXT,
    PRIMARY KEY(attempt_id,position_no),
    FOREIGN KEY(attempt_id,position_no) REFERENCES fundamentals_answers(attempt_id,position_no)
);

-- Bootstrap independent Fundamentals assessment-bank rows from verified practice.
-- Neither reruns nor subsequent practice changes overwrite existing bank rows.
INSERT INTO lesson_assessment_bank
(lesson_id,source_practice_card_id,prompt,option_a,option_b,option_c,option_d,correct_no,explanation)
SELECT l.id,q.card_id,q.question_text,o.option_a,o.option_b,o.option_c,o.option_d,o.correct_no,q.explanation
FROM practice_questions q
JOIN cards k ON k.id=q.card_id
JOIN activities a ON a.id=k.activity_id AND a.activity_type='PRACTICE'
JOIN sections s ON s.id=a.section_id
JOIN lessons l ON l.id=s.lesson_id
JOIN courses c ON c.id=l.course_id AND c.code='FUNDAMENTALS'
JOIN (
    SELECT practice_card_id,
    MAX(CASE WHEN pos=1 THEN option_text END) option_a,
    MAX(CASE WHEN pos=2 THEN option_text END) option_b,
    MAX(CASE WHEN pos=3 THEN option_text END) option_c,
    MAX(CASE WHEN pos=4 THEN option_text END) option_d,
    MAX(CASE WHEN is_correct THEN pos END) correct_no
    FROM (
        SELECT practice_card_id,option_text,is_correct,
        ROW_NUMBER() OVER(PARTITION BY practice_card_id ORDER BY id) pos
        FROM practice_options
    ) numbered
    GROUP BY practice_card_id
    HAVING COUNT(*)=4 AND SUM(is_correct)=1 AND COUNT(DISTINCT CAST(option_text AS BINARY))=4
    AND SUM(CASE WHEN CHAR_LENGTH(TRIM(option_text))=0 THEN 1 ELSE 0 END)=0
) o ON o.practice_card_id=q.card_id
LEFT JOIN lesson_assessment_bank b ON b.source_practice_card_id=q.card_id
WHERE b.id IS NULL AND CHAR_LENGTH(TRIM(q.question_text))>0;

SELECT l.title,COUNT(b.id) AS enabled_bank_questions,
CASE WHEN COUNT(b.id)>=30 THEN 'Ready' ELSE 'Needs questions' END AS bank_status
FROM lessons l JOIN courses c ON c.id=l.course_id AND c.code='FUNDAMENTALS'
LEFT JOIN lesson_assessment_bank b ON b.lesson_id=l.id AND b.enabled=TRUE
GROUP BY l.id,l.title,l.lesson_number ORDER BY l.lesson_number;

use nori;
