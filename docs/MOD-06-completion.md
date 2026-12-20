# MOD-06 — Pilot learning session

## Scope and status

Implemented MOD-06D–G and the MOD-06H integration for the five Hiragana vowels.
Java compilation passed with JDK 25. All FXML files parsed as XML. Live FXML
loading was attempted but the sandbox JavaFX toolkit could not access a display.
A live MySQL check was not performed (the shell has no NORI_DB_PASSWORD).
Manual acceptance checks below remain to be run.

| Task | Implementation |
|---|---|
| 06D | Curriculum models and seven read-only content DAOs, ordered by curriculum/card sort order |
| 06E | LearningSessionService validates a published KANA section and builds all study cards followed by linked practice questions |
| 06F | Scene Builder-compatible learning-session.fxml; stacked card layout, kana/example display, optional packaged pronunciation, four-choice practice, feedback, Back and Continue |
| 06G | StudentCardProgressDAO; composite per-student/per-card completion and separate transactional practice attempts |
| 06H | Studyboard to Roadmap to learning session, safe empty/unpublished states, resume and review, compile and manual checklist |

## Prepare the database in DBeaver

Do not delete your existing database or rerun the full seed script against
already-populated tables. This change does not execute any SQL on your database.

For an existing Nori database with the five learning and five practice cards:
1. Connect to the `nori` schema in DBeaver as a database administrator.
2. Execute `database/06_card_progress.sql` as a script.
3. Check the seed data using the queries below.
4. Execute `database/07_publish_pilot.sql`. Its result must show Hiragana with
   `published = 1`. It only publishes the first lesson when its pilot content
   passes basic matching and option-count checks.
5. Confirm the app's restricted database account can select the curriculum and
   select/insert/update the progress tables. Launch with the existing
   `NORI_DB_PASSWORD` environment variable.

For a **new, empty** database only, execute scripts in dependency order:
01_create_accounts, 02_onboarding, 03_curriculum, **05_learning_cards**,
**04_curriculum_seed**, 06_card_progress, 07_publish_pilot.
The corrected seed script expects the cards tables to already exist and is
not intended to be rerun. The first activity IDs are now assigned after the
activities exist, and the learning-card ID is captured before inserting practice.
The corrected 02 script also has a missing semicolon restored.

### Check the pilot content

```sql
SELECT a.activity_type, COUNT(*) AS cards, SUM(k.estimated_minutes) AS minutes
FROM courses c
JOIN lessons l ON l.course_id = c.id
JOIN sections s ON s.lesson_id = l.id
JOIN activities a ON a.section_id = s.id
JOIN cards k ON k.activity_id = a.id
WHERE c.code = 'FUNDAMENTALS' AND l.lesson_number = 1 AND s.sort_order = 1
GROUP BY a.activity_type;
```

Expected: STUDY = 5 cards, 5.00 min; PRACTICE = 5 cards, 2.50 min.
The combined card workload is 7.50 minutes.

```sql
SELECT p.title AS practice_card, kc.character_text, kc.reading,
       q.question_text, COUNT(o.id) AS options,
       SUM(o.is_correct) AS correct_options
FROM practice_questions q
JOIN cards p ON p.id = q.card_id
JOIN activities a ON a.id = p.activity_id
JOIN sections s ON s.id = a.section_id
JOIN lessons l ON l.id = s.lesson_id
JOIN courses c ON c.id = l.course_id
LEFT JOIN kana_content kc ON kc.card_id = q.target_learning_card_id
LEFT JOIN practice_options o ON o.practice_card_id = q.card_id
WHERE c.code = 'FUNDAMENTALS' AND l.lesson_number = 1 AND s.sort_order = 1
GROUP BY p.id, p.title, kc.character_text, kc.reading, q.question_text, p.sort_order
ORDER BY p.sort_order;
```

Expected: 5 rows, linked kana あ/い/う/え/お, 4 options and 1 correct option
per question. If any links are missing or wrong, correct the existing data
before publication. Do not blindly rerun the seed.

## Manual acceptance checklist (MOD-06H)

Use a fresh student account that has completed onboarding and selected Fundamentals.

- [ ] Sign in, open Studyboard, choose Open Roadmap.
- [ ] Hiragana exposes Basic Vowel Sounds; Katakana and unseeded lessons are Coming soon.
- [ ] Start / Resume presents あ, い, う, え, お, then five questions.
- [ ] Continue on a learning card saves completion; Back displays the preceding card.
- [ ] A question cannot be checked without choosing an answer.
- [ ] Correct answer displays positive feedback; wrong answer displays the correct answer and explanation.
- [ ] Both correct and wrong submissions complete that practice card. Back and forward within the current session do not create duplicate attempts.
- [ ] Leave via the sidebar or Return to roadmap, then Start / Resume; first incomplete card opens.
- [ ] Finish every card: 10/10 completed, session workload 7.5 minutes, accuracy reported independently for answers given in that session.
- [ ] Log out and back in; Start / Resume opens the completion summary; Review starts again from card one without resetting earned progress.
- [ ] Sign in as a different new student; progress starts at zero.
- [ ] Check persisted rows in DBeaver:

```sql
SELECT * FROM student_card_progress ORDER BY student_id, card_id;
SELECT * FROM practice_attempts ORDER BY id;
```

For a new student after one complete uninterrupted run: 10 progress rows and
5 attempt rows. Review adds attempts, but not duplicate progress rows.

## Learning concepts

- Models represent individual database rows.
- DAOs use prepared statements, try-with-resources and ordered query results.
- SessionCard combines a Card with kana content or a question and its options.
- LearningSessionService owns session ordering, current position, validation,
  accuracy and completion; the controller only handles rendering and clicks.
- The primary key prevents duplicated card completion. A transaction saves
  a practice attempt and its completion together or rolls both back.

## Intentional limits

The current session supports only KANA study and multiple-choice practice.
The other lesson slots are not populated by this module. Audio is optional,
using a classpath resource from kana_content.audio_path; the pilot has no audio
assets yet. Accuracy in the final screen is for answers submitted in the
current view, whereas card completion persists between restarts.
The daily planner, assessments, full content, analytics and other question
types remain for later modules. Direct JDBC remains the school-project stack.
