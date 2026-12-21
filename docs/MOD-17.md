# MOD-17 — N5 course content

The N5 roadmap provides 25 chapters of study references. New empty N5 curriculum slots load the same content as editable drafts. Opening a saved revision or an existing published lesson preserves it. A chapter being visible in the roadmap does not imply that its required sections or assessment are published.

## Listening

Open a chapter and expand Listening. Play the Kaiwa, answer the comprehension question and reveal the transcript or English translation. Questions opens the individual Mondai exercise 1 prompts. Try answering aloud before selecting the English meaning. The reply is an example, and only comprehension is scored.

- The original CD folders are under `src/main/resources/audio/n5/`. Keep these materials private unless you have permission to distribute them.
- Each dialogue uses `Kaiwa/Lesson N.mp3`. Its speaker lines, translations and Nori comprehension check are in `content/n5-kaiwa.txt`.
- The 124 prompts in `content/n5-listening.txt` follow the order of the spoken questions in `Mondai/Lesson N/1.mp3`. Clips in `questions/NN-Q.mp3` omit the introduction, example and spoken item numbers. Lesson 19 has four prompts. All other chapters have five. Keep the clip numbers aligned when editing the prompts.
- The lesson editor accepts a classpath MP3 path and uses ¶ for line breaks in transcripts and translations. No database change is required. Old system voice cards use the matching recording when their transcript matches. Unmatched custom text still uses system speech.
- The Listening menu also opens exercises 2–4 where applicable. The remaining 37 tracks supply 23 picture questions, 102 true/false checks and eight number pairs. Listen through the beep before deciding whether the final statement matches the conversation. Lesson 4 includes the extra number drill.
- The first three fields of `content/n5-mondai.txt` identify the lesson, exercise and spoken item. For example, `04-2-1.mp3` and `04-2-1.jpg` in `audio/n5/drills/` are the first picture item in lesson 4. These two- and three-choice drills are optional roadmap practice. They do not enter the four-choice curriculum import or count toward required progress.

## Assessment banks

In Question Bank, choose an N5 lesson. An empty bank opens with 30 editable questions. For a partially saved bank, choose **Load missing N5 questions**. This skips matching prompts, including disabled ones. Review the preview and choose **Add questions** to save. The saved count changes only after confirmation.

Each bank combines vocabulary recognition, sentence translation, kanji readings, passage comprehension and CD listening. The comprehension items reuse lesson material. A reading with the same title or question as the Kaiwa is excluded to avoid revealing the answer. Existing attempts retain their saved questions and keys.

## Publication record · 21 December 2026

All 25 N5 lessons were published in the local MySQL database in a single JDBC transaction. Each lesson has a saved revision, a descriptive title, and 30 enabled assessment questions. The installation used the system administrator as the revision owner and recorded each publication as `MOD17_SEED_PUBLISH_LESSON_<id>` in `staff_audit`. The database contains 210 required sections, 1,493 study cards and 1,493 practice cards. Study cards comprise 996 vocabulary, 133 grammar, 140 kanji, 75 reading and 149 listening items.

The live schema only accepts the legacy spelling `GRAMMER`. When MySQL rejects the grammar section type with check error 3819, the importer retries with that spelling. The learning screens support both spellings.

A temporary student completed all 25 chapters through the app services in a rolled-back MySQL transaction. Checks covered study and assessment resume, practice answers, assessment review, failure at 11/15, passing at 12/15, lesson 2 appearing on a fresh daily plan after lesson 1 and full course completion. No test student or progress was retained.

All 282 listening items passed headless JavaFX navigation and answer checks. All 282 audio resources decoded. JavaFX entered playback for lesson 19, replayed the conversation and disposed the player on Stop. The headless check used a simulated display. Physical speaker output and visible layout still need a desktop spot check.

## Checks for a fresh database

Publication is local to the database. A fresh installation needs its own publication through the system administrator screens.

1. Review chapter titles, study materials, practice keys and explanations. Reconcile any existing saved revisions with the new listening rows.
2. Save and confirm at least 30 valid enabled assessment questions per chapter, 750 across the course.
3. Preview and publish reviewed lessons in Curriculum. Verify replay, Stop, the last question of lesson 19, and the transition from Kaiwa to questions on a desktop with audio.
4. Check progress, resuming sessions, the randomized 15-question assessment, passing at 12 correct, and the next lesson in the daily plan using student accounts.
