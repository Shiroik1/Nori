-- Create typed learning content and persistent assessment attempts.
-- Run against nori after 06_card_progress.sql. Existing pilots may use GRAMMER.
-- Japanese vocabulary, readings, meanings and optional audio.
CREATE TABLE IF NOT EXISTS vocabulary_content (
    card_id BIGINT PRIMARY KEY,
    word VARCHAR(150) NOT NULL, reading VARCHAR(150) NOT NULL, meaning VARCHAR(255) NOT NULL,
    part_of_speech VARCHAR(50), audio_path VARCHAR(255),
    FOREIGN KEY (card_id) REFERENCES cards(id)
);
-- Additional example words or sentences attached to study cards.
CREATE TABLE IF NOT EXISTS card_examples (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, card_id BIGINT NOT NULL,
    japanese_text TEXT NOT NULL, reading TEXT, english_text TEXT NOT NULL,
    sort_order INT NOT NULL, UNIQUE(card_id,sort_order), FOREIGN KEY(card_id) REFERENCES cards(id)
);
-- Grammar patterns, meanings and formation rules.
CREATE TABLE IF NOT EXISTS grammar_content (
    card_id BIGINT PRIMARY KEY, pattern_text VARCHAR(255) NOT NULL,
    meaning TEXT NOT NULL, formation TEXT NOT NULL, explanation TEXT,
    FOREIGN KEY(card_id) REFERENCES cards(id)
);
-- Kanji readings, meanings and stroke information.
CREATE TABLE IF NOT EXISTS kanji_content (
    card_id BIGINT PRIMARY KEY, character_text VARCHAR(10) NOT NULL, meanings TEXT NOT NULL,
    onyomi TEXT, kunyomi TEXT, stroke_count INT, FOREIGN KEY(card_id) REFERENCES cards(id)
);
-- Passages, translations and reading support.
CREATE TABLE IF NOT EXISTS reading_content (
    card_id BIGINT PRIMARY KEY, passage TEXT NOT NULL, reading_support TEXT,
    translation TEXT NOT NULL, FOREIGN KEY(card_id) REFERENCES cards(id)
);
-- Recording paths, transcripts and translations.
CREATE TABLE IF NOT EXISTS listening_content (
    card_id BIGINT PRIMARY KEY, audio_path VARCHAR(255) NOT NULL,
    transcript TEXT NOT NULL, translation TEXT NOT NULL, FOREIGN KEY(card_id) REFERENCES cards(id)
);

-- A NULL score means the student can resume this attempt.
-- Resumable assessment attempts and submitted scores.
CREATE TABLE IF NOT EXISTS fundamentals_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, student_id BIGINT NOT NULL, lesson_id BIGINT NOT NULL,
    score INT, submitted_at DATETIME, started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    open_slot INT GENERATED ALWAYS AS (CASE WHEN score IS NULL THEN 1 ELSE NULL END) STORED,
    UNIQUE(student_id,lesson_id,open_slot), CHECK(score BETWEEN 0 AND 15),
    FOREIGN KEY(student_id) REFERENCES accounts(id), FOREIGN KEY(lesson_id) REFERENCES lessons(id)
);
-- Question snapshots and choices saved for each assessment attempt.
CREATE TABLE IF NOT EXISTS fundamentals_answers (
    attempt_id BIGINT NOT NULL, position_no INT NOT NULL, prompt TEXT NOT NULL,
    option_a VARCHAR(500) NOT NULL, option_b VARCHAR(500) NOT NULL,
    option_c VARCHAR(500) NOT NULL, option_d VARCHAR(500) NOT NULL,
    correct_no INT NOT NULL, selected_no INT,
    PRIMARY KEY(attempt_id,position_no), FOREIGN KEY(attempt_id) REFERENCES fundamentals_attempts(id),
    CHECK(position_no BETWEEN 1 AND 15), CHECK(correct_no BETWEEN 1 AND 4), CHECK(selected_no BETWEEN 1 AND 4)
);

use nori;
