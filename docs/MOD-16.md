# MOD-16 — Curriculum and administration

## Setup in DBeaver

Run `database/16_curriculum_admin.sql` on the existing Nori schema after scripts 01–15 with a schema administrator. It adds revision and question history and fills missing N5 slots from 01 through 25. Rerunning preserves authored content. The app still needs only SELECT, INSERT and UPDATE.

Sign in through teacher login as the system administrator. Curriculum, Question Bank and Settings require an active system administrator. In Settings you can disable or restore a teacher without erasing their assignments. Classes still manages teacher creation and class access. Students are managed under Students.

## Publish a lesson

1. In Curriculum choose an unpublished slot and enter the lesson title. Add rows with the form, paste text, or open a UTF-8 file. Use Preview to check the answers. Save draft creates a revision. Opening an older revision and saving it creates a new copy.
2. In Question Bank select the same lesson. Add rows or open a file, review the questions and save. Each lesson needs at least 30 valid enabled questions. To correct or disable a question, select it, click Edit, change the row or checkbox, and update it. New attempts use the revised bank. Existing attempts retain their saved questions and answers.
3. Return to Curriculum, select the slot and review the saved lesson, practice keys and enabled bank in Preview. Confirm publication only after checking the language, explanations and answers. Published study material is locked. A lesson with existing sections cannot be overwritten.
4. Check the student lesson list, Library, practice and assessment. Publishing preserves slot IDs, course order, previous progress and assessment history. An earlier unpublished lesson may still hold up the sequential plan.

## Import format

Use one row per line. Separate fields with a vertical bar. Blank lines and lines starting with # are ignored. No embedded vertical bars or line breaks are supported. Files are limited to 500,000 characters. The editor replaces its contents when opening a file. No database changes occur until save.

A curriculum row has type, section title, three study fields, practice prompt, four choices, correct choice number (1–4) and optional explanation. Rows with the same section title share one type and are grouped in order of first appearance. Each pair creates two required one-minute cards.

| Type | First field | Second field | Third field |
| --- | --- | --- | --- |
| VOCABULARY | Word | Reading | Meaning |
| GRAMMAR | Pattern | Meaning | Formation |
| KANJI | Character | Meanings | Optional on reading |
| KANA | Character | Reading | Optional example word |
| READING | Passage | Translation | Optional reading support |
| LISTENING | Audio path | Transcript | Translation |

```text
VOCABULARY|People|学生|がくせい|student|How do you read 学生?|がくせい|せんせい|ひと|ともだち|1|学生 means student.
```

A bank row starts with the prompt, four choices and correct choice number. Optional fields in order are explanation, passage, audio path, transcript and translation. Keep empty separators before later fields. New prompts must be unique within a lesson.

```text
What does 学生 mean?|teacher|student|friend|parent|2|学生 is read がくせい.
```

Audio references resolve under `src/main/resources/audio/`, for example `/audio/n5/01.wav`. Include the same resources in each client build. Import checks that MP3, WAV or M4A resources exist. Verify playback manually.

## Manual checks

- Reopen a draft after signing out. Verify that students still see an unpublished slot.
- Try a duplicate option, invalid key, missing audio file and duplicate bank prompt. Check that no partial import appears.
- Save a different revision from another client. The old editor should reject a stale save.
- Verify that 29 valid questions block publishing. With 30, publish and confirm that disabling one is rejected.
- Begin an assessment, update a bank entry, then resume. The original question and grading key should remain unchanged.
- Verify an ordinary teacher cannot open these tools. Disable and restore a teacher, then check their class assignments.
