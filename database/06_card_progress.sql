-- Store student card completion and practice history.
-- Run once after 05_learning_cards.sql.
-- Unique completion records for each student and card.
CREATE TABLE IF NOT EXISTS student_card_progress (
    student_id BIGINT NOT NULL,
    card_id BIGINT NOT NULL,
    completed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (student_id, card_id),
    FOREIGN KEY (student_id) REFERENCES accounts(id),
    FOREIGN KEY (card_id) REFERENCES cards(id)
);

-- Saved practice answers used for accuracy and revision.
CREATE TABLE IF NOT EXISTS practice_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    practice_card_id BIGINT NOT NULL,
    selected_option_id BIGINT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    attempted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES accounts(id),
    FOREIGN KEY (practice_card_id) REFERENCES practice_questions(card_id),
    FOREIGN KEY (selected_option_id) REFERENCES practice_options(id)
);

use nori;
