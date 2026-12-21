# MOD-18 · Course verification and release checks

## Run the check

Sign in as the system administrator. Open **Curriculum → Release checks · Fundamentals and N5 → Run release checks**. The scan runs in the background and reads saved MySQL rows and resources from the current client. It leaves the editor and all saved data untouched. Run it again after saving changes or replacing resources. Each result shows the local time of the scan.

The school release covers Fundamentals lessons 1–3 and N5 lessons 1–25. N4 through N1 are outside this check. The report identifies issues by course and lesson, with card IDs, question IDs or resource paths where applicable.

- Confirm the expected lesson numbers, publication status, selectable courses and required study types. Both grammar spellings are supported.
- Check study fields, empty activities, practice links within each section, four distinct nonblank choices and one correct option per practice question.
- Validate enabled assessment questions against the import format and require 30 distinct valid prompts per lesson. Japanese scripts are compared separately.
- Resolve study and assessment media plus the bundled Kaiwa, spoken questions, Mondai recordings and picture sets. The media count is the number of distinct referenced files found on this client.

Review assessment findings in **Question Bank**. Verify the saved curriculum and client resources for missing material. Preserve published card IDs and historical attempts. A successful structural check does not certify the language, answer meanings, rights to distribute recordings or physical playback.

## Local verification · 21 December 2026

| Check | Result |
| --- | --- |
| MySQL saved courses | 28 of 28 published, zero structural findings |
| Study and practice | 1,728 study cards and 1,728 practice cards |
| Enabled assessment banks | 985 valid questions across both courses |
| Local media | 282 recordings and 23 picture sets |
| JavaFX | Curriculum loaded, check completed, editor contents preserved on a simulated display |
| Student services | Both courses completed with temporary students. Resume, retake, 11/15 failure, 12/15 pass, review and next-lesson planning passed |
| Negative checks | Detected unpublished lesson, blank word meaning, missing audio, invalid practice key and 29-question bank. Signed-out access denied |

The negative checks and student runs used transactions that were rolled back. No test account, attempt or broken course data was retained. No schema migration is required for this panel.

## Before a classroom demonstration

- [ ] Review Japanese, translations, furigana, distractors and answer keys with a Japanese reader. Check permission before sharing textbook scans or CD material.
- [ ] On each target desktop, confirm Japanese fonts and display scaling. Play and replay a conversation, stop it, then try lesson 19's fourth spoken question and a picture question.
- [ ] Confirm the client connects to the intended database. The default JDBC host is localhost. A separate LAN computer needs the server address configured first. Run the checks on the second client to verify its resource copy.
- [ ] With dedicated demo accounts, sign out mid-lesson and resume on another client. Check teacher class visibility and confirm ordinary staff and students cannot open system administrator tools.
- [ ] Confirm the database backup and restore procedure before changing the classroom installation.

## MOD-18B · Desktop layout

The student and administration shells resize with the window. At widths below 1,030 pixels or heights below 660 pixels, the sidebar and header use compact spacing. Short windows allow the sidebar to scroll. The Studyboard stacks the daily goal and exam panels below 650 pixels of available panel width. The sign-in, registration and onboarding screens use a scrollable container.

Both shells passed headless JavaFX sizing checks at 820 × 480, 960 × 600, 1,100 × 730 and 1,440 × 730. The compact sidebar measured 174 pixels and the regular sidebar measured 210. Verify font rendering, focus indicators and display scaling on the classroom monitors.

## MOD-18C · Classroom connection

In IntelliJ, open Run → Edit Configurations → Environment variables. Set these on each client and restart the app. The same variables work in a shell that runs the Maven wrapper. Keep credentials out of source control.

| Variable | Local default | Classroom setting |
| --- | --- | --- |
| NORI_DB_HOST | localhost | Server IPv4 address or DNS hostname |
| NORI_DB_PORT | 3306 | MySQL TCP port |
| NORI_DB_USER | nori_app | Assigned application account |
| NORI_DB_PASSWORD | Required | Application account password |

Use **Check database connection** on the sign-in screen. It checks access to the N5 course record. If it fails, check the host, port, account permissions and server availability before signing in.

Two Java clients connected concurrently using localhost and 127.0.0.1. Both saw the same 28 lessons and passed structural checks. Each saw only its own uncommitted test account. Both transactions were rolled back. Invalid port, malformed host and absent password were rejected.

The current server listens on 127.0.0.1 only. For a future physical LAN trial, the server owner will need to configure MySQL to listen on the classroom interface, restrict firewall access to the trusted clients and provision a restricted application account for those clients. Keep the server off the public internet. No server listener, account or firewall settings were changed. Avoid switching to a remote host until it is ready.

## MOD-18D · Media and content

Use **Curriculum → Release checks → Test speaker**. The sample is lesson 19’s last spoken question, 次の誕生日に何歳になりますか。 Press it again to replay. Stop, closing the panel and leaving the page release the player. Confirm the audio is intelligible at a normal classroom volume.

All 282 listening controls and audio decodes passed. Playback, replay, stop and the speaker test were exercised with a simulated display. The runtime could not verify physical speaker output. All 25 saved N5 revisions, 1,493 practice keys and 750 assessment rows matched the bundled materials. All 235 Fundamentals practice answers matched their kana readings. These checks establish consistency. A Japanese reader still needs to check language quality and acceptable alternatives.

## MOD-18E · Backup and recovery

Run `database/backup.sh` from the project root on macOS with the MySQL command-line tools installed. The terminal needs the same environment variables as the client. IntelliJ run configuration variables are not automatically available to a separate terminal. Run during a quiet period without schema changes.

The script creates a timestamped, owner-only SQL file in the Git-ignored `backups` directory. It contains personal data, password hashes and assessment records. Keep an encrypted copy on a separate device. Never include the backup in student installations or share it in a public repository. Back up the matching project resources separately, including the private audio and image files.

The app account lacks SHOW VIEW. The script exports all base tables and appends the two invoker views from `15_teacher_monitoring.sql`. If a view changes on the server, reconcile its definition with that file before exporting. Server accounts and grants are outside this snapshot.

The 21 December snapshot contained 37 tables and 17,886 rows. Every exported row matched an independent second export. The rows loaded into an offline SQLite copy, and both reporting views returned the same counts as MySQL. The isolated MySQL process crashed during initialization, before importing data. A full MySQL restore remains unverified.

### Restore rehearsal on a separate MySQL 8.4 instance

1. In DBeaver, verify the connection is to a disposable server. Create an empty database named `nori` using utf8mb4. Use an account permitted to create tables and views. Never import over the running classroom database.
2. Select the empty database and use Tools → Execute script with the saved SQL file. Check for errors and confirm 37 base tables and two views.
3. Configure a test client for that instance, then verify sign-in and run Release checks. Compare the lesson, card and question counts with the source. Inspect the reports, resume a saved session and play a recording with the matching resource files.
4. Keep the original server and backup intact until the restored copy passes these checks.

## Classroom demonstration · five minutes

Use dedicated demo accounts. Prepare a student with one lesson’s required cards finished so the assessment can start immediately.

1. **0–1 min** · Check the connection, sign in as a student and show the daily plan and study streak.
2. **1–2 min** · Open an N5 chapter. Show furigana, add a vocabulary card to a deck and play a Kaiwa.
3. **2–3 min** · Answer a picture question and review the explanation. Show a practice answer and resume a partially completed section.
4. **3–4 min** · Open an unlocked assessment, answer one question and resume it. Show a previous result and the 12/15 passing rule.
5. **4–5 min** · Sign out, open the teacher view and show class progress. Switch to the system administrator to demonstrate Release checks.
