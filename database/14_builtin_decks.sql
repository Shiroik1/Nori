-- Support built-in kana decks and their review scheduling.
USE nori;
-- Run after script 13. Personal cards have a NULL source, including any
-- existing personal deck named Hiragana or Katakana.
SET @install_builtin = IF(
    EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema=DATABASE() AND table_name='flashcards' AND column_name='builtin_card_id'),
    'SELECT 1',
    'ALTER TABLE flashcards ADD COLUMN builtin_card_id BIGINT NULL,
     ADD UNIQUE KEY uq_builtin_student_card (student_id,builtin_card_id),
     ADD CONSTRAINT fk_builtin_source FOREIGN KEY (builtin_card_id) REFERENCES kana_content(card_id)'
);
PREPARE install_builtin FROM @install_builtin;
EXECUTE install_builtin;
DEALLOCATE PREPARE install_builtin;
