# MOD-09 — Lesson Assessment System

## Install in DBeaver

Select the existing `nori` database and execute `database/11_lesson_assessments.sql`
after scripts 08 and 09. The script creates a reusable independent assessment bank,
creates supplementary snapshot storage, and imports the existing verified
Fundamentals practice questions into the bank as initial content. Expected bank
counts are Hiragana 46, Katakana 46, Special Sounds 143.

The old `fundamentals_attempts` and `fundamentals_answers` tables remain in use
for all courses. This intentional choice preserves existing student IDs, attempts,
scores, unanswered positions and submitted results without copying or renaming
tables. Their names are historical. The import is safe to rerun and never
overwrites existing independently edited bank questions.

## Student flow

1. Open Roadmap and choose Assessment & history on a lesson.
2. Complete its required study and practice cards before starting a new attempt.
   Optional cards/sections are not required. An empty required section/activity
   cannot unlock an assessment, and a published lesson needs at least 30 valid
   enabled questions in its bank.
3. Start or resume an assessment. Each new attempt randomly selects 15 distinct
   bank question IDs and shuffles the four choices of every selected question.
4. Confirm each answer. Confirmation saves it immediately. Confirmed answers
   cannot be changed. Closing the app or navigating away preserves it.
5. On the last question, choose Submit assessment and confirm. A passed result
   requires 12 correct answers (80%). There is no timer in this simplified module.
6. Review the submitted answers, correct choices, explanations and supporting
   content. The history screen retains all submitted scores and the best score.
7. Retake without limit. A lower retake score does not revoke a previously
   earned pass.

One unfinished attempt per student per lesson is enforced by the existing unique
open-slot key. Resuming keeps the selected questions, choice order and confirmed
answers. If all answers were saved but the final submission was interrupted,
resuming completes grading. A repeated identical answer or submission returns
without overwriting the original results. Attempts do not create ordinary practice
attempts or change card completion. A lesson is complete when its required cards
are complete and any submitted attempt has passed.

The Roadmap reflects these rules for Fundamentals and future N5 lessons.
Course completion counts completed lessons, including assessment passes.
A course with unpublished lesson slots cannot be marked complete.

## Bank authoring

A bank row is independent of practice after importing. DBeaver can insert or
edit records in `lesson_assessment_bank`. Populate lesson_id, prompt, four
nonblank distinct option texts, correct_no (1–4), and explanation. Set enabled
to TRUE for verified questions. Leave source_practice_card_id NULL for newly
authored assessment questions. Optional passage supports reading; audio_path
is a packaged JavaFX-playable resource path. Optional transcript and translation
are shown only during review. Keep historical audio resources at the original
paths; the snapshot records the path, not a copy of the audio bytes.

The engine works with all published/selectable courses, but this module only
seeds Fundamentals; N5 assessment authorship is still pending. The initial
Fundamentals assessment bank intentionally uses existing practice prompts.
Additional independent question variants can be added without changing code or
historical attempts.

Legacy attempts from MOD-07 retain their exact prompt, options, selected answers
and scores. They do not have new explanation or support snapshots, so their
review only displays the available saved data.

## Implementation

- LessonAssessmentDAO: general eligibility, validated bank, immutable
  question/option snapshots, student-scoped attempt history, transactional
  answer confirmation and scoring. Locks serialize concurrent starts/updates;
  the existing unique key also prevents duplicate open attempts.
- AssessmentController and assessment.fxml: assessment overview, history,
  question sequence, confirmation, progress, score, and post-submission review.
  During an attempt the query returned to the controller contains only the
  question prompt, options and any passage/audio reference.
- RoadmapController: shows assessment availability and derived lesson completion.
- StudentShellController: separate assessment navigation and audio cleanup.
  The existing learning and practice card system stays independent.
- The legacy FundamentalsAssessmentDAO was replaced by LessonAssessmentDAO.

With direct JDBC, the app suppresses answer keys until submission in its normal
UI; a student with database credentials could inspect tables independently.
The module follows the school's simplified architecture and is not intended as
a tamper-proof exam platform.

## Manual verification checklist

- [ ] Script 11 returns 46, 46, 143; rerun with the same counts.
- [ ] Confirm legacy best scores and any previously unfinished assessment survived.
- [ ] A new student cannot start before all required cards are complete.
- [ ] A published lesson with a bank smaller than 30 cannot start a new attempt.
- [ ] Finish a lesson's required cards, start and see 15 questions.
- [ ] Check that options contain no grading feedback during the assessment; a
  question requires a selection and confirmation. Leaving before confirmation
  does not save that selection.
- [ ] Confirm two answers, log out and back in, then resume at question three
  with the original choices in their original order.
- [ ] Submit 11/15, then retake and submit 12/15. Inspect the fail/pass boundary.
- [ ] Submit a lower score after passing; best score and lesson completion remain.
- [ ] Review result history and correct/selected options. A second student sees
  their own history only.
- [ ] Verify that an N5 reading/listening assessment can show its support and
  post-answer transcript once author-created N5 bank content is available.
- [ ] After all three Fundamentals lessons are passed, Roadmap displays Course complete.

Useful DBeaver queries:

```sql
SELECT lesson_id, COUNT(*) AS bank_count
FROM lesson_assessment_bank WHERE enabled=TRUE GROUP BY lesson_id;

SELECT student_id, lesson_id, score, started_at, submitted_at
FROM fundamentals_attempts ORDER BY id DESC;

SELECT attempt_id, position_no, selected_no, correct_no
FROM fundamentals_answers ORDER BY attempt_id, position_no;
```

## Verification performed

JDK 25 Maven offline compilation and FXML XML parsing passed.
An isolated SQLite compatibility check (adapted MySQL syntax) loaded the
Fundamentals content with and without the original pilot and ran the new bank
migration twice. It checked all 235 bank entries, legacy result preservation,
required and optional curriculum eligibility, N5 eligibility, one open attempt,
distinct 15-question sets, snapshot isolation from bank edits, owner-scoped
history and review, duplicate conditional answer writes, incomplete submission
counts, and grading results at 11, 12 and 15. This check did not exercise actual
MySQL row locks or live JDBC driver behavior. The app UI was not run against a
live database because the execution shell does not have NORI_DB_PASSWORD.
No permanent automated testing framework was added.
