# MOD-07 · Japanese Fundamentals

## Install in DBeaver

Select the existing nori database. Run each file with Execute SQL Script in one connection,
stopping on errors. Use an account with schema and temporary-table permissions.

1. If student_card_progress and practice_attempts are missing, run database/06_card_progress.sql.
2. Run database/08_learning_content.sql for the five additional content types, examples and assessments.
3. Run database/09_fundamentals.sql. Expect verified_pairs = 235 and result = Ready.
4. If the result differs, inspect the existing pilot for incomplete or conflicting rows.
   The script fills missing slots and leaves existing questions, answer options and student records intact.
   It commits additions and withholds new publication when validation fails.
   It assumes the original pilot layout. Back up custom curriculum edits before importing.

For a fresh schema use 01, 02, 03, 05, 04, 06, 08, 09 in that order.
The database account in 01 must already exist. Script 07 only publishes the old pilot.
Existing installations can check for the onboarding flag with
`SHOW COLUMNS FROM student_profiles LIKE 'has_exam_target';`.
If absent, run `ALTER TABLE student_profiles ADD COLUMN has_exam_target BOOLEAN DEFAULT FALSE;`
and set it true for existing students with an exam target.

## Study and completion

Open Studyboard → Open Roadmap. Each of Hiragana and Katakana has ten sections and
46 characters. Special Sounds has 26 sections and 143 items. It covers voiced and
semi-voiced rows, contracted sounds in both scripts, small tsu, vowel length and loanword sounds.
Readings use pronunciation-based romanization. Some katakana examples show native words
in katakana for decoding practice. The Listen to example control uses the installed Japanese
system voice (Kyoko on macOS or a Japanese System.Speech voice on Windows). A supplied
classpath audio_path takes priority. No voice files or online services are required for text practice.

Each section presents study cards followed by linked four-choice questions. Answers receive
immediate feedback and completion credit even after mistakes. Review creates new practice
attempts. Completing the lesson cards unlocks its assessment. Each attempt draws 15 distinct
questions from that lesson's practice bank, snapshots the prompts and shuffled choices,
and saves each confirmed answer. Reopen an unfinished assessment to resume. Results appear
after the last answer. Passing requires 12/15. Retakes preserve the best result. Finish all
46 sections and pass all three lessons to see Course complete on the Roadmap.

## Other content types

For each published section create STUDY and PRACTICE activities with ordered cards.
Use one matching content row per study card and optionally add ordered card_examples.
Link at least one practice question to each study card with four options and one correct answer.
Use GRAMMER on legacy schemas. New schemas also accept GRAMMAR. Reading questions retain the
passage. Listening questions support replay and show transcript and translation after checking.
Listening audio_path points to a playable resource under src/main/resources.
These renderers do not populate the separate N5 course.

## Verification

JDK 25 Maven compilation and XML parsing passed. An isolated SQLite compatibility run checked
the seed with and without the original pilot, two consecutive imports, retained progress,
235 pairs, 940 options and the assessment SQL for access, resume, duplicate submissions,
retakes and 11/12/15 scores. The compatibility run adapted MySQL syntax and skipped the
MySQL-specific activity-description update. It does not verify MySQL execution or the JavaFX UI.

On a live installation check the Ready result, sign in and reopen a partial section,
listen to an example, complete a lesson and leave an assessment after two answers.
Resume on question three. Verify that 11 fails and 12 passes, then confirm that another
student sees independent progress. Verify course completion after all three passes.
