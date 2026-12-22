package com.tofudev.nori.service;

import com.tofudev.nori.dao.FlashcardDAO;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public class FlashcardService {
    private final FlashcardDAO dao = new FlashcardDAO();

    // Require a student session and return the account ID.
    private long student(Flashcard card) {
        if (!SessionManager.hasRole(UserRole.STUDENT))
            throw new IllegalStateException("Sign in as a student.");
        long id = SessionManager.getCurrentUser().getId();
        if (card != null && card.studentId() != id)
            throw new IllegalStateException("Student session changed.");
        return id;
    }

    // Load the student's available flashcards and review information.
    public List<Flashcard> list() throws SQLException {
        long owner = student(null);
        dao.ensureKanaDecks(owner, DailyPlanService.today());
        return dao.list(owner);
    }

    // List the student's personal deck names.
    public List<String> personalDecks() throws SQLException {
        return dao.personalDecks(student(null));
    }

    // Save a vocabulary word in the chosen personal deck.
    public boolean addWord(String deck, Draft word) throws SQLException {
        validate(deck, word.front(), word.back(), "");
        return dao.addWord(student(null), deck.strip(), word.front().strip(), word.back().strip(),
                DailyPlanService.today());
    }

    // Validate and save a flashcard owned by the student.
    public void save(Flashcard original, String deck, String front, String back, String notes) throws SQLException {
        if (original != null && original.builtIn())
            throw new IllegalArgumentException("Built-in cards are read-only.");
        validate(deck, front, back, notes);
        dao.save(student(original), original, deck.strip(), front.strip(), back.strip(), notes.strip(),
                DailyPlanService.today());
    }

    // Check the required flashcard text and deck fields.
    private void validate(String deck, String front, String back, String notes) {
        if (deck == null || front == null || back == null || deck.isBlank() || front.isBlank() || back.isBlank())
            throw new IllegalArgumentException("Enter a deck, front and back.");
        if (deck.strip().length() > 60)
            throw new IllegalArgumentException("Use at most 60 characters for the deck name.");
        if (front.length() > 10000 || back.length() > 10000 || notes.length() > 10000)
            throw new IllegalArgumentException("Keep each side and notes within 10,000 characters.");
        if (deck.strip().endsWith(" · Built-in") || deck.strip().equals("All decks"))
            throw new IllegalArgumentException("Choose another personal deck name.");
    }

    // Change whether a flashcard is available for review.
    public void archive(Flashcard card) throws SQLException {
        dao.archive(student(card), card);
    }

    // Record the review rating and update the next due date.
    public void rate(Flashcard card, Flashcard.Rating rating) throws SQLException {
        dao.rate(student(card), card, rating, LocalDateTime.now(ZoneId.of("Asia/Yangon")));
    }

    public record Draft(String deck, String front, String back) {
    }

    // Build a flashcard draft from previously studied material.
    public Draft fromLibrary(long cardId) throws SQLException {
        return draft(new StudyContentService().libraryCard(cardId));
    }

    // Convert supported study content into flashcard fields.
    public Draft draft(SessionCard card) {
        return switch (card.content()) {
        case KanaContent k ->
            new Draft("Kana", k.getCharacterText(), lines(k.getReading(), k.getExampleWord(), k.getExampleMeaning()));
        case VocabularyContent v ->
            new Draft("Vocabulary", v.word(), lines(v.reading(), v.meaning(), v.partOfSpeech()));
        case KanjiContent k -> {
            String base = "";
            if (!card.examples().isEmpty()) {
                var word = card.examples().getFirst();
                base = word.japaneseText() + (word.reading() == null ? "" : " (" + word.reading() + ")") + " — "
                        + word.englishText();
            }
            yield kanjiDraft(k.characterText(), k.meanings(), k.kunyomi(), k.onyomi(), base);
        }
        case GrammarContent g ->
            new Draft("Grammar", g.patternText(), lines(g.meaning(), g.formation(), g.explanation()));
        case ReadingContent r -> new Draft("Reading", r.passage(), lines(r.translation(), r.readingSupport()));
        case ListeningContent l ->
            new Draft("Listening", card.getCard().getTitle(), lines(l.transcript(), l.translation()));
        default -> throw new IllegalArgumentException("Unsupported study material.");
        };
    }

    // Build a kanji flashcard draft from readings and related words.
    public static Draft kanjiDraft(String character, String meaning, String kun, String on, String base) {
        return new Draft("Kanji", character, lines(meaning, kun == null || kun.isBlank() ? "" : "Kun’yomi   " + kun,
                on == null || on.isBlank() ? "" : "On’yomi   " + on, base));
    }

    // Combine nonblank text into a readable multiline value.
    private static String lines(String... parts) {
        return Arrays.stream(parts).filter(s -> s != null && !s.isBlank()).collect(Collectors.joining("\n"));
    }
}
