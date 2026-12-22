package com.tofudev.nori.service;

import com.tofudev.nori.dao.*;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import java.sql.SQLException;
import java.util.List;

public class StudyContentService {
    // Load the required data from its source.
    public StudyContent load(String type, long id) throws SQLException {
        return switch (type) {
        case "KANA" -> new KanaContentDAO().findByCardId(id);
        case "VOCABULARY" -> new VocabularyContentDAO().findByCardId(id);
        case "GRAMMAR", "GRAMMER" -> new GrammarContentDAO().findByCardId(id);
        case "KANJI" -> new KanjiContentDAO().findByCardId(id);
        case "READING" -> new ReadingContentDAO().findByCardId(id);
        case "LISTENING" -> new ListeningContentDAO().findByCardId(id);
        default -> throw new IllegalArgumentException("Unsupported section type.");
        };
    }

    // Load previously studied material available for review.
    public List<LibraryDAO.Entry> library() throws SQLException {
        return new LibraryDAO().findStudied(student());
    }

    // Load the studied card and its content after checking library access.
    public SessionCard libraryCard(long id) throws SQLException {
        LibraryDAO.Entry entry = new LibraryDAO().findStudiedCard(student(), id);
        if (entry == null)
            throw new IllegalArgumentException("This card is not in your studied library.");
        Card card = new CardDAO().findById(id);
        StudyContent content = load(entry.type(), id);
        if (card == null || content == null)
            throw new IllegalStateException("Study content is unavailable.");
        return new SessionCard(card, content, new CardExampleDAO().findByCardId(id), null, List.of());
    }

    // Require a signed-in student and return their account ID.
    private long student() {
        if (!SessionManager.hasRole(UserRole.STUDENT))
            throw new IllegalStateException("Student authentication is required.");
        return SessionManager.getCurrentUser().getId();
    }
}
