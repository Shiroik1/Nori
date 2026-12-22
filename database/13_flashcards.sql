-- Store personal flashcards and review history.
USE nori;
-- Run after script 12. Existing daily assignments remain unchanged.
-- Student-owned cards and their review scheduling state.
CREATE TABLE IF NOT EXISTS flashcards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    deck VARCHAR(60) NOT NULL,
    front_text TEXT NOT NULL,
    back_text TEXT NOT NULL,
    notes TEXT NOT NULL,
    due_date DATE NOT NULL,
    interval_days INT NOT NULL DEFAULT 0,
    last_rating VARCHAR(10),
    revision INT NOT NULL DEFAULT 0,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (student_id) REFERENCES accounts(id),
    CHECK (interval_days BETWEEN 0 AND 180),
    CHECK (last_rating IN ('AGAIN','HARD','GOOD','EASY'))
);
-- Recorded ratings and review history.
CREATE TABLE IF NOT EXISTS flashcard_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    flashcard_id BIGINT NOT NULL,
    rating VARCHAR(10) NOT NULL,
    reviewed_at DATETIME NOT NULL,
    next_due DATE NOT NULL,
    FOREIGN KEY (flashcard_id) REFERENCES flashcards(id),
    CHECK (rating IN ('AGAIN','HARD','GOOD','EASY'))
);
-- Flashcard reviews assigned to a saved daily plan.
CREATE TABLE IF NOT EXISTS daily_flashcard_tasks (
    plan_id BIGINT NOT NULL,
    position_no INT NOT NULL,
    flashcard_id BIGINT NOT NULL,
    estimated_minutes DECIMAL(7,2) NOT NULL,
    PRIMARY KEY(plan_id,position_no),
    UNIQUE(plan_id,flashcard_id),
    FOREIGN KEY(plan_id) REFERENCES daily_study_plans(id),
    FOREIGN KEY(flashcard_id) REFERENCES flashcards(id)
);
