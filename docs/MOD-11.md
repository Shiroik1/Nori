# MOD-11 — Daily Study Plan and Recommendations

## Install

In DBeaver, select `nori` and execute `database/12_daily_study_plans.sql` after
MOD-09 and MOD-10. The script adds only two tables and is safe to rerun. It does
not replace existing student, card, practice, or assessment records.

Run Nori using the existing MySQL connection settings. The MySQL server should
use Myanmar local time (Asia/Yangon), as existing completion/attempt timestamps
are local DATETIME values; the planner uses Asia/Yangon calendar dates.

## Student flow

1. Open Studyboard. A plan is created on first access for the selected course
   and today's date. The same assignment is reloaded on every subsequent visit.
2. Each task group shows the lesson/section, reason, completed count, and
   estimated minutes. Click **Start next task** to open the next unfinished group.
3. Only the assigned cards open in the learning renderer. Practice and review
   tasks use the ordinary saved practice answers, without creating a separate
   independent Practice screen batch. Assessments use the existing MOD-09 engine.
4. Confirming a study card or answer saves progress immediately. Returning to
   Studyboard reloads the checklist; exiting halfway preserves completed cards.
   Work done through Roadmap/Practice also satisfies corresponding plan tasks.
5. Change the daily goal using the 10–240 minute spinner. Today's saved plan
   retains its original goal; the new goal is used for the next day's plan.
   Refresh also loads the correct plan when the calendar day changes.

## Deterministic plan rules

- Carry unfinished prior assignments forward before adding new work. Duplicate
  outstanding assignments for a card are deduplicated. The original assignment
  date is preserved, so a review completed after that date is not carried again.
- Due reviews come next. A previously correct question is due seven calendar days
  after the last answer; a previously incorrect question is due after three days.
  Among due reviews, the oldest answer is prioritized.
- Weak-area practice follows: questions whose latest answer was incorrect one
  or two days ago. Questions answered today are not immediately assigned again.
- New content is assigned only from the first unfinished lesson of the selected
  course, in section order, with study before related practice. Only required
  cards (and any study prerequisite of a required practice question) are assigned.
  Empty required sections and unpublished lesson slots stop sequential planning.
  Later already-published lessons remain freely browsable in Roadmap.
- When assessment eligibility is met, schedule an assessment (or a retake/resume)
  instead of beginning the following lesson. Allow 15 estimated minutes for it.
  Submission satisfies the daily assessment task, even with a failed score;
  passing the lesson still requires 12/15. A failed lesson is eligible for retake
  on a subsequent plan.
- Assign a prefix of tasks that fits the goal using card estimates. If even the
  first task is longer than the goal, it is included to avoid deadlock. No extra
  new work is automatically appended after today's plan is finished; the student
  can continue independently through Roadmap. For a new unpublished course,
  there may be no assigned tasks.
- Card completion uses existing unique progress records. A review needs a saved
  attempt on or after its origin date; old practice completions do not count.
  Assessment completion uses submission since origin date or an existing pass.
  Completion and availability are derived rather than copied into task flags.
- Unpublished tasks are excluded from the available-work denominator and shown
  as unavailable, rather than being considered complete. A completed task
  remains completed in the checklist if content is later unpublished.

## Estimated exam pace

For a matching selected course and exam level, estimate the daily new-content
workload from published required-card estimates and 15 minutes per remaining
lesson assessment, divided by the days until the reserved revision period starts.
If the course has unpublished lessons, no full-course pace estimate is shown.
The estimate excludes additional reviews and failed assessment retakes. It is a
lower-bound planning aid, not a guarantee of readiness or actual elapsed time.
The revision period and exam date use the existing onboarding profile.

## Code overview

- `DailyPlanDAO`: prepared JDBC queries for candidate cards, prior tasks, saved
  plans and derived completion; uses a transaction and account-row lock for plan
  insertion. Unique student/course/date prevents duplicate plans.
- `DailyPlanService`: deterministic priority selection, budget calculation, review
  intervals, next task grouping, goal updates and exam pace.
- `StudyboardController`: goal editor, plan checklist, progress and course status.
- `LearningSessionService.startDaily`: loads only assigned study/practice cards
  through existing content and grading code. Lesson assessment navigation reuses
  the standard assessment controller. Both return to Studyboard on exit.

## Manual verification

- [ ] Run script 12 twice and confirm two new tables exist.
- [ ] Open a new student's Studyboard. Verify a plan is created with the student's
  goal and selected course, and today's plan doesn't change on refresh/relogin.
- [ ] Begin daily learning, finish some cards, leave, and reopen. Only remaining
  assigned cards should open; the same saved card cannot increase progress twice.
- [ ] Finish an assigned practice question from the ordinary Practice page and
  verify Studyboard shows it as complete on refresh.
- [ ] Check completed estimated minutes, assessment task completion on submission,
  and independent lesson-pass status for 11/15 and 12/15.
- [ ] Change the goal and verify the current plan stays fixed; the next day uses
  the new goal, and unfinished tasks are carried first.
- [ ] With previous correct and incorrect answers dated sufficiently far in the
  past, verify due and weak reviews and that a new answer satisfies the review.
- [ ] Unpublish a lesson and verify its remaining tasks become unavailable; new
  sequential plans stop at the unpublished lesson rather than skipping it.
- [ ] Log in as another student. Verify plans, completion and reviews are isolated.
- [ ] Check a matching exam target, an unpublished course, a past exam date, and
  a date within the reserved revision window.
- [ ] Check layout, scrolling, study, review and assessment return navigation in
  the live JavaFX window.

## Verification performed

Offline Maven compilation and FXML XML parsing passed. A temporary Java check
exercised the priority algorithm, budget, carryover deduplication, practice-source
prerequisites, unpublished gap, assessment and resume behavior. An isolated
SQLite compatibility check (adapted MySQL schema syntax) loaded Fundamentals,
ran script 12 twice, and verified date uniqueness, candidate queries, student
isolation, completion through real progress records, and publication status.
No permanent automated test framework was added. Live MySQL/JDBC transactions,
row locks, and JavaFX visual behavior remain unverified; no live database records
were modified.
