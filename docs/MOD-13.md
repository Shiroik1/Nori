# MOD-13 — Personal flashcards and revision

## Setup

In DBeaver, run `database/13_flashcards.sql` against the existing Nori database
after script 12. This adds `flashcards`, `flashcard_reviews` and
`daily_flashcard_tasks`. The script can be rerun. Earlier plans keep their assignments.
The Studyboard queries the new tables, so apply the script before starting the updated app.

## Using flashcards

1. Open Flashcards and choose New card. Type a deck name or select an existing deck.
   Enter both sides and optional notes. Alternatively, select a completed study
   card in Library and choose Make flashcard. The editable copy is independent
   of the course. Listening material uses a text prompt and transcript.
2. Search the current deck or all decks. Review due cards, cards last rated
   Again or Hard, the whole selection, or a single selected card.
3. Choose Show answer, then select a rating. Each button previews the next
   interval. The app commits each rating and its new schedule together.
   Leaving early preserves rated cards. Unrated due cards remain available.
4. Edit a card to change its content or deck while retaining its schedule.
   Archiving removes it from active decks and future assignments. Archived
   content and review history stay in MySQL. There is no restore screen.

## Scheduling decisions

New cards are due immediately. Dates use Asia/Yangon. Each rating starts the
next interval from the review date, including early reviews.

| Rating | Next interval |
| --- | --- |
| Again | 1 day |
| Hard | Half the previous interval, rounded down, minimum 2 days |
| Good | Double the previous interval, minimum 3 days |
| Easy | Triple the previous interval, minimum 7 days |

The maximum interval is 180 days. The oldest due date comes first, with weak
cards first on the same date. Each review session shows each selected card once.

New daily plans schedule personal cards from all decks after unfinished course
tasks and before ordinary reviews, weak practice and new lessons. Each card
uses half an estimated minute. Cards added after plan creation can be studied
immediately through Flashcards. They enter subsequent plans if still due.
A rating from either screen completes the corresponding daily task.
Flashcard reviews leave course progress, practice accuracy and assessments unchanged.

The application scopes card reads and changes to the signed-in student. A revision
number rejects stale edits or duplicate ratings across clients. Direct database
access remains subject to the permissions of the shared JDBC account.

## Verification

Offline Maven compilation, JavaFX stylesheet parsing, FXML handler checks and
isolated Java scheduling checks passed. Adapted SQLite checks covered script
reruns, owner isolation, stale updates, review history, archiving and daily tasks.
Live MySQL and desktop rendering still need verification on a configured machine.

Check that two students see separate cards, that partial daily reviews resume,
and that editing a card on one client prevents a stale rating from a second.
Verify the flat mint authentication background, dialog buttons, deck filters,
long Japanese text and review controls in the running app.
