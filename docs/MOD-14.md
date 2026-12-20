# MOD-14 — Study streaks, Nori Sensei and kana decks

## Setup

Run `database/14_builtin_decks.sql` in DBeaver on the existing Nori database
after scripts 09 through 13. Use an account allowed to alter tables. This adds
a nullable source reference and a unique student/source key to flashcards.
Existing personal cards keep their content and review history. The script
checks for the column before altering the table.

## Student experience

- Studyboard shows the current streak and Nori Sensei, a rule-based rice ball
  mascot. Its expressions respond to milestones, reviews, completion and return
  after a break. Milestones include 3, 7, 14, 30, 60, 100 and 365 days, plus
  multiples of 50. Messages appear on Studyboard only.
- My Progress shows the current and longest streak, total active days and a
  calendar from the first study month through the current month. It covers all
  courses. A green cell marks activity. The outlined cell marks today.
- Flashcards has Hiragana and Katakana shortcuts. Each opens the corresponding
  46 basic characters, with readings, examples and meanings from published
  Fundamentals lessons 1 and 2. The two decks load on first opening Flashcards
  for each student. They can be rated but cannot be edited or archived.
  An unrated built-in character is new. After the first rating, it enters the
  existing review schedule. Personal cards still become due on creation.
- On vocabulary and kanji cards use **Add to deck**. On kana cards use
  **Save example word**. Choose an existing personal deck or type a new name.
  Saving preserves the current card and does not grant study credit. The same
  front and back in that deck are detected before inserting. The Library
  shortcut remains available for creating and editing a full draft.

## Streak rules

A first study-card completion, saved practice answer, submitted assessment or
flashcard rating qualifies. Activity dates come from the existing records,
including prior study and archived cards. Multiple events on a day count once.
Login, viewing material, creating cards and unfinished assessments alone do
not count. A streak through yesterday remains active until today ends. After a
missed day the current count resets, preserving the longest streak and history.
The app uses Myanmar calendar dates and assumes existing MySQL DATETIME values
are in Myanmar local time.

The system administrator can see per-student counts on Students. Other staff
do not receive a global student list. The simplified schema has no class
assignments yet. The summary excludes personal card contents and notes.

## Verification

Offline compilation, CSS parsing, FXML handler checks, isolated streak and
rating checks and adapted SQLite checks were run. The latter cover existing
pilot data, two students, 46 unique cards per script, repeated setup, preservation
of ratings, duplicate word checks and qualifying activity dates. The MySQL-specific
ALTER and prepared DDL still require verification against live MySQL.

In a configured app, reopen Flashcards after rating a built-in card, save a
word twice during a lesson and verify the lesson stays in place. Switch
accounts to verify independent schedules. Check the calendar after rating a
card, and use the Studyboard calendar link to view the same day.
