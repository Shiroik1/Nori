# MOD-12 — JLPT examination preparation planner

The student Settings screen saves a JLPT level, exam date and 1–12 revision
weeks. The default is four weeks. Existing onboarding targets appear automatically.
Studyboard and My Progress link to the editor. Removing a target requires confirmation.

No new migration is needed. This module uses the profile columns from script 02 and
the daily plans from script 12. Apply the existing MOD-11 script if it is still pending.
Dates follow Asia/Yangon. The exam date is entered by the student.

## How the forecast works

- The first revision date is the exam date minus the reserved weeks. Study days
  include today and end the day before revision starts.
- The remaining workload includes required card estimates and 15 minutes for
  each published lesson whose assessment has yet to be passed.
- The suggested minutes per day equal remaining minutes divided by study days,
  rounded up. The estimated finish is the last study date at the saved daily goal.
  These estimates assume the full goal is available each day. Reviews, retakes,
  breaks and the daily plan's lesson boundaries can delay actual completion.
- A goal below the suggested pace triggers a warning. The planner leaves the
  student's goal, course selection and today's saved plan unchanged.
- A complete forecast needs a matching N5 course with published lessons and
  available assessments. Unpublished material prevents a full forecast. The
  Fundamentals workload is shown separately when viewing that course.
  N4 through N1 support countdowns while their courses are unavailable.
- During the revision period, newly generated plans for the matching course fill
  spare time with previously attempted questions, oldest first. These extra
  reviews exclude today's answers and previously assigned cards. Optional extra
  revision tasks expire each day. Existing carryover and due-review rules continue.
- Exam day and expired dates have separate messages. The target remains editable.
  Existing study history and ordinary daily planning continue.

## Visual changes

The shared Matcha & Washi palette uses warm paper, mint, peach and lavender.
Student and staff navigation share the new header and sidebar. Authentication,
Studyboard, progress, practice, forms and learning cards use the updated styling.

## Manual checks

1. Log in without a target, then save N5 and a future date in Settings.
   Reopen Studyboard and My Progress and compare the countdown and revision date.
2. Switch the progress filter between Fundamentals and N5. Check that an
   incomplete N5 curriculum has no whole-course projection.
3. Set N2, then try today and a past date. Confirm countdown-only support,
   exam-day messaging and validation of past dates.
4. In a fully published N5 dataset, compare a low and high daily goal. Check
   the forecast and verify a changed goal leaves today's assignments intact.
5. Check the first day of revision, an expired saved target and target removal.
   Verify another student's profile, practice records and assessment history stay intact.
6. Inspect the login and registration forms, both navigation shells, the
   date picker, progress bars, focus states and scrolling on a desktop display.
