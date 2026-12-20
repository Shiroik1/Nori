# MOD-10 — Student Progress Tracking

## Setup

No new database migration is required. Use the existing `nori` database with
MOD-06 through MOD-09 schema/content scripts applied, including
`database/11_lesson_assessments.sql`. Run the application normally from IntelliJ
with its existing MySQL environment settings.

## Student experience

- **Progress**: select a course to see completed lessons, unique study and
  practice card counts, required-card completion, first-answer accuracy,
  accuracy across all submitted practice attempts, estimated remaining workload,
  category progress, lesson assessment status and the 30 most recent saved events.
- **Roadmap**: all published lessons in selectable courses remain browsable.
  Unpublished lesson slots remain visible as Coming soon. Section progress,
  lesson assessment status and course completion share the same rules as Progress.
- **Studyboard**: Continue opens the next unfinished required section or the lesson
  assessment. It stops at unpublished lesson slots rather than skipping them.
  Completing the course makes Roadmap available for review.
- **Library**: search or filter previously completed study cards by course and
  category. Opening a card uses the existing study renderer in read-only mode;
  no new completion or practice record is generated.
- Resuming a learning section skips cards already completed before opening it,
  including completed cards beyond an earlier incomplete card. Review from the
  beginning remains available on Roadmap.

## Rules

1. Each `(student_id, card_id)` completion counts once. A practice card counts as
   completed after a submitted answer, even if incorrect. Extra attempts affect
   accuracy/history, but never inflate completed-card counts.
2. The first-answer accuracy denominator is the number of distinct attempted
   practice cards in the selected course; use the first saved attempt per card.
   The separate total-attempt count includes all practice attempts. No answers
   means no accuracy yet, not 0% accuracy.
3. Section counts include optional cards; required-card counts exclude optional
   sections, activities and cards. A lesson is complete only when its required
   study/practice work is complete and at least one submitted assessment scored
   12/15 or more. The existing MOD-09 assessment eligibility logic is reused.
4. Course completion requires all planned lesson slots to be complete. Draft
   lessons do not contribute card totals or estimates yet, but still count as
   unfinished lesson slots. An unavailable course cannot be complete.
5. Category counts group study cards by their section type (Kana, Vocabulary,
   Kanji, Grammar, Reading or Listening); practice cards have a separate Practice
   category. Categories summarize completion, not proficiency.
6. Workload is the sum of estimated minutes on published required study/practice
   cards. A completed card earns its estimate once. Remaining minutes are total
   minus earned estimates, never actual elapsed study time. Assessment, optional
   content, review time and unpublished content are excluded.
7. History is based on saved first study completions, submitted practice attempts
   and submitted assessments. Rereading a card does not create a history event.
   Recorded events can remain visible after their lesson is unpublished.

## Implementation

- `StudentProgressDAO`: aggregate existing completion/attempt tables, rather than
  persisting duplicate progress percentages or study timers.
- `StudentProgressService`: shared section, lesson, category, course and sequential
  recommendation rules; reuses the assessment DAO for completion eligibility.
- `ProgressController`, `RoadmapController`, `StudyboardController`: presentation
  and navigation of derived student progress.
- `LibraryDAO`, `LibraryController`, `StudyContentService`: student-scoped completed
  study material and reusable card content loading; single-card read-only preview.
- `LearningSessionService`: skip work already completed during resume without
  changing full-section review or independent practice batches.

Daily study plans, due-review scheduling, goal completion and exam projections
are not implemented here; those belong to subsequent modules.

## Manual verification checklist

- [ ] Log in with a new student. Progress starts at zero and Library is empty.
- [ ] Learn a few cards, then open Progress and Library. Verify the expected
  unique counts and search by kana/reading/gloss where applicable.
- [ ] Open and reread a Library card. Verify neither progress nor history changes.
- [ ] Answer a practice card incorrectly, then correctly in a later practice
  attempt. Completion counts only once; first-answer accuracy stays unchanged,
  while all-attempt accuracy and history reflect both records.
- [ ] Leave a section with incomplete cards between completed cards; Resume skips
  completed work, while review from the beginning still opens all cards.
- [ ] Complete required cards while leaving optional cards unfinished. Verify
  assessment eligibility and required progress, without marking optional work done.
- [ ] Submit 11/15, retake with 12/15, then submit a lower score. Confirm lesson
  completion only begins at the pass and remains after the lower retake.
- [ ] Finish the three Fundamentals lessons. Course completion is shown on
  Studyboard, Roadmap and Progress.
- [ ] Switch to N5. Unpublished slots block sequential recommendations; any
  later published lesson still remains browsable on Roadmap.
- [ ] Switch accounts and confirm Progress, history and Library are student-scoped.
- [ ] Verify sidebar navigation, scrolling, Japanese text and playback in the
  actual JavaFX window on the target computer.

## Verification performed

Maven offline compilation on JDK 25 and FXML XML parsing passed. An isolated
SQLite compatibility check (adapted MySQL syntax) loaded Fundamentals with and
without the original pilot records, checking the 235 study and 235 practice cards,
352.5 estimated required minutes, repeated answers, optional content, course and
student isolation, recent history and Library eligibility. Temporary Java checks
also verified the derived lesson statuses and sequential unpublished-slot behavior.
These checks do not replace a live MySQL/JDBC and JavaFX UI check. The shell did
not have the database password and could not access a JavaFX display. No existing
database records were changed, and no automated test framework was added.
