-- Persist resumable practice batches and their selected answers.
-- Run once (safe to rerun) after 06_card_progress.sql.
-- Resumable practice sessions with their selected mode and status.
CREATE TABLE IF NOT EXISTS practice_batches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    mode VARCHAR(20) NOT NULL,
    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at DATETIME NULL,
    open_slot INT GENERATED ALWAYS AS (CASE WHEN finished_at IS NULL THEN 1 ELSE NULL END) STORED,
    UNIQUE(student_id, open_slot),
    CHECK(mode IN ('UNANSWERED','MISTAKES','REVIEW')),
    FOREIGN KEY(student_id) REFERENCES accounts(id)
);

-- Ordered practice questions and responses for each batch.
CREATE TABLE IF NOT EXISTS practice_batch_items (
    batch_id BIGINT NOT NULL,
    position_no INT NOT NULL,
    practice_card_id BIGINT NOT NULL,
    attempt_id BIGINT NULL,
    PRIMARY KEY(batch_id, position_no),
    UNIQUE(batch_id, practice_card_id),
    UNIQUE(attempt_id),
    FOREIGN KEY(batch_id) REFERENCES practice_batches(id),
    FOREIGN KEY(practice_card_id) REFERENCES practice_questions(card_id),
    FOREIGN KEY(attempt_id) REFERENCES practice_attempts(id),
    CHECK(position_no > 0)
);

use nori;
