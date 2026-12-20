package com.tofudev.nori.service;

import com.tofudev.nori.dao.FlashcardDAO;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

public class FlashcardService {
    private final FlashcardDAO dao=new FlashcardDAO();

    private long student(Flashcard card) {
        if(!SessionManager.hasRole(UserRole.STUDENT)) throw new IllegalStateException("Sign in as a student.");
        long id=SessionManager.getCurrentUser().getId();
        if(card!=null && card.studentId()!=id) throw new IllegalStateException("Student session changed.");
        return id;
    }

    public List<Flashcard> list() throws SQLException {return dao.list(student(null));}

    public void save(Flashcard original,String deck,String front,String back,String notes) throws SQLException {
        if(deck.isBlank() || front.isBlank() || back.isBlank()) throw new IllegalArgumentException("Enter a deck, front and back.");
        if(deck.strip().length()>60) throw new IllegalArgumentException("Use at most 60 characters for the deck name.");
        if(front.length()>10000 || back.length()>10000 || notes.length()>10000)
            throw new IllegalArgumentException("Keep each side and notes within 10,000 characters.");
        dao.save(student(original),original,deck.strip(),front.strip(),back.strip(),notes.strip(),DailyPlanService.today());
    }

    public void archive(Flashcard card) throws SQLException {dao.archive(student(card),card);}
    public void rate(Flashcard card,Flashcard.Rating rating) throws SQLException {
        dao.rate(student(card),card,rating,LocalDateTime.now(ZoneId.of("Asia/Yangon")));
    }

    public record Draft(String deck,String front,String back) {}
    public Draft fromLibrary(long cardId) throws SQLException {
        var card=new StudyContentService().libraryCard(cardId);
        return switch(card.content()) {
            case KanaContent k -> new Draft("Kana",k.getCharacterText(),lines(k.getReading(),k.getExampleWord(),k.getExampleMeaning()));
            case VocabularyContent v -> new Draft("Vocabulary",v.word(),lines(v.reading(),v.meaning(),v.partOfSpeech()));
            case KanjiContent k -> new Draft("Kanji",k.characterText(),lines(k.meanings(),k.onyomi(),k.kunyomi()));
            case GrammarContent g -> new Draft("Grammar",g.patternText(),lines(g.meaning(),g.formation(),g.explanation()));
            case ReadingContent r -> new Draft("Reading",r.passage(),lines(r.translation(),r.readingSupport()));
            case ListeningContent l -> new Draft("Listening",card.getCard().getTitle(),lines(l.transcript(),l.translation()));
            default -> throw new IllegalArgumentException("Unsupported study material.");
        };
    }
    private String lines(String... parts) {
        return Arrays.stream(parts).filter(s->s!=null && !s.isBlank()).collect(Collectors.joining("\n"));
    }
}
