# MOD-08 — Interactive Practice and Answer Grading

## Setup

In DBeaver, select the existing `nori` database and execute
`database/10_practice_batches.sql` as a script. It requires MOD-06's
`student_card_progress` and `practice_attempts` plus the existing curriculum tables.
It is safe to execute again. No previous progress or attempt history is replaced.

Launch Nori and sign in as an onboarded student. From Roadmap, confirm at least
one study card, then open Practice in the sidebar.

## Student flow

- Unanswered questions: up to ten questions for study cards already completed,
  ordered by curriculum, that the student has never answered.
- Review mistakes: up to ten randomized questions whose most recent answer was incorrect.
- Mixed review: up to ten randomized questions the student has answered before.
- Resume: continue the existing batch from its first unanswered question. Question
  order is saved. Option order is shuffled when entering or reopening a batch.
- End batch: explicitly close an unfinished batch while keeping its submitted
  answers and completion credit.

Only published lessons and questions linked to completed study cards are available.
Practice uses the same stacked card interface and four-choice grading service as
the existing Roadmap learning session. Reading questions keep their passage;
listening questions keep the audio replay and post-answer transcript. Kana,
vocabulary, grammar and kanji recognition use the same four-choice renderer.

Checking an answer reveals correctness, correct choice and the stored explanation.
The selected and correct choices are highlighted. Incorrect answers still earn
ordinary practice completion credit. There is no assessment pass threshold in
ordinary practice.

The Practice overview reports available questions, first-answer accuracy calculated
from the earliest saved attempt per available question, and mistake count calculated
from the latest saved attempt. A later correct answer removes a question from
mistake review without erasing earlier mistakes or changing first-answer accuracy.

## Implementation

- `PracticeGradingService`: validates four unique nonblank choices, question
  ownership, exactly one correct choice and selected option membership.
- `PracticeBatchDAO`: finds learned/published questions, maintains one open batch
  per student, persists ordered question IDs, links submissions to existing
  attempt history and checks owner/position. A row lock prevents concurrent
  duplicate writes for a batch item.
- `StudentCardProgressDAO`: records the selected option and DB correctness;
  commits the attempt, unique card completion and batch item together. A changed
  or invalid option causes the transaction to fail rather than saving a stale grade.
- `LearningSessionService`: uses the same card host for standalone practice
  and Roadmap study/practice, including feedback when revisiting an answered card.
- `PracticeController` and `practice.fxml`: overview, review modes and resume.

The existing Fundamentals assessments stay unchanged. The latest simplified
MOD-08 scope is four-option multiple choice. Free typing, matching, sentence
ordering and free-text translation remain future exercise formats.

## Manual verification (live app)

- [ ] Fresh onboarded student: Practice lists zero available questions and offers
  Study on Roadmap. A second student's progress does not appear.
- [ ] Study the five vowels without completing their practice. Unanswered offers
  five questions; first-answer accuracy is unavailable until an answer is saved.
- [ ] Start unanswered. No Check Answer until an option is selected. Four options
  display in shuffled order.
- [ ] Answer incorrectly. Feedback explains the correct reading and card completion
  is recorded. Continue; return to the previous question. Feedback persists and
  another attempt must not be recorded.
- [ ] Navigate to Practice or log out after answering two questions. Resume opens
  the first unanswered question. Complete the rest; summary counts all answers
  in the batch, including answers saved before logging out.
- [ ] Review mistakes; answer correctly. Mistake count decreases; first-answer
  accuracy is unchanged. Mixed review includes previously answered questions.
- [ ] End an unfinished batch. Previously saved answers remain and a new batch
  can start.
- [ ] Confirm the practice cards count as completed on Roadmap and assessment
  unlock logic still works.
- [ ] Use reading/listening fixtures when available to check passage/audio
  replay and post-answer transcript without exposing it before grading.

DBeaver inspection:

```sql
SELECT * FROM practice_batches ORDER BY id DESC;
SELECT * FROM practice_batch_items ORDER BY batch_id, position_no;
SELECT * FROM practice_attempts ORDER BY id DESC;
SELECT * FROM student_card_progress ORDER BY completed_at DESC;
```

## Verification performed

Maven JDK 25 offline compilation passed. All FXML files parsed as XML and
git diff whitespace checks passed. A temporary Java grading check exercised
correct, incorrect, invalid and duplicate choices. A temporary isolated
SQLite compatibility check adapted MySQL syntax, exercised eligibility, first
and latest accuracy, ownership, batch ordering, repeat submission, early
submission rejection, reopening, the unique open-batch constraint and unchanged
card progress after correction. It did not execute actual MySQL row locks or
load the JavaFX UI. No permanent automated test framework was added.

Live MySQL verification still requires the configured Nori DB password and
a running database; live UI checks require launching the app normally.
Batch data retains references to current question content, so publishing/editing
curriculum while a batch is in progress may require ending the batch and starting
another. Option ordering is not snapshotted; formal assessment snapshots are
separate. Standalone practice limits each batch to ten items and preserves submitted
answers only, not a selection that has not yet been checked.
