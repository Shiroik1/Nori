# MOD-15 — Teacher monitoring

## Installation

1. In DBeaver, open the existing Nori database with a schema administrator.
2. Run `database/15_teacher_monitoring.sql` after scripts 01 through 14.
   It creates six tables and two invoker-security views. Running it again
   preserves classes, notes, tasks, accounts and earned results. The existing
   application account needs SELECT, INSERT and UPDATE on the Nori database.
3. Sign in through teacher login with an existing active STAFF account whose
   `is_system_admin` flag is true. The migration grants no new administrator rights.
4. In **Classes**, create a class and a teacher account if needed. Assign the
   teacher to the class. In **Students**, open an unassigned student, choose
   the class and select **Save class**. Refresh the teacher's roster.

## Access and workflow

The system administrator sees all students, including those who have not
finished onboarding. Only the system administrator manages classes, staff
access, teacher creation, student transfers and student activation. Multiple
teachers can supervise a class. A student has at most one current class.
Reassigning a student preserves learning records. Disabled students cannot
sign in again. Disabling an account does not remotely close an existing app.

Teachers see assigned classes only. Membership is checked again for detail,
notes, tasks and reports. Refresh reloads the roster. A page already open on
another client is a snapshot until it is refreshed. The shared JDBC credentials
remain a trusted-school-LAN design. A direct database client using those
credentials is outside the application's role checks.

- **Overview** shows the filtered roster, active student counts over the last
  seven Myanmar dates, submitted assessment pass rate, attention indicators,
  and completed versus published required cards in each selected course.
- **Students** supports class, name, username, course and attention filtering.
  Detail includes study streaks, daily activity, the current plan, exam status,
  roadmap and section counts, first-answer accuracy, assessments, incorrect
  answers, practice weaknesses and aggregate flashcard statistics. Assessment
  history includes unfinished attempts but hides their questions and keys.
- **Analytics** adds daily active-student counts and attention totals per class.
  Assessment metrics count attempts across courses. They include retakes.
  Daily activity estimates use first study completions, each practice attempt,
  15 minutes per submitted assessment and half a minute per rated flashcard.
  These estimates do not measure elapsed time.
- **Reports** exports the current filtered selection to a UTF-8 CSV. A profile
  also offers an individual CSV. Reports include progress and streak counts.
  Private notes, task text, passwords, flashcard contents and answers are excluded.
  Report preparation is audited before the file write, so an audit entry alone
  does not prove that a file was saved.
- **Classes** shows assigned teachers and the latest 50 staff actions. Audit
  entries record the actor and operation without storing passwords or note text.

## Support rules and tasks

Attention flags cover no activity, seven or more days since last study,
unfinished onboarding, disabled accounts, two or more failed submissions
without a pass for the same lesson, and practice cards missed at least twice
whose latest answer is still incorrect. Flags are computed from saved records.

Only the author can read their private notes or withdraw their pending tasks
while they have student access. Optional tasks are a separate Studyboard
checklist. Students can mark their own tasks done. Teachers see that status.
Tasks stay with the student after a class transfer. Completing one does not
increase a streak, change a grade, complete a lesson or affect daily assignments.
No staff action in this module edits earned learning progress.

## Verification

Offline Maven compilation, stylesheet parsing, FXML ID and action checks,
Java alert/filter/CSV checks and adapted SQLite checks were run. The database
checks covered separate classes, unassigned students, transfers, access removal,
inactive staff, submitted and unfinished attempts, repeated mistakes, notes,
and student-only task completion. Live MySQL and rendered JavaFX remain unverified.

For a LAN check, sign in as two teachers with different classes, move a student
between them, then try opening the old profile and exporting the stale selection.
Confirm the old teacher loses access, the new teacher sees earned results and
neither teacher can read the other's private notes. Check task completion through
a student login and confirm progress and assessment history remain unchanged.
