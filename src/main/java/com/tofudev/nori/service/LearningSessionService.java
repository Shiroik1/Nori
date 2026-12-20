package com.tofudev.nori.service;

import com.tofudev.nori.dao.*;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;

public class LearningSessionService {
    private final LessonDAO lessonDAO = new LessonDAO();
    private final SectionDAO sectionDAO = new SectionDAO();
    private final LearningActivityDAO activityDAO = new LearningActivityDAO();
    private final CardDAO cardDAO = new CardDAO();
    private final KanaContentDAO kanaDAO = new KanaContentDAO();
    private final PracticeQuestionDAO questionDAO = new PracticeQuestionDAO();
    private final PracticeOptionDAO optionDAO = new PracticeOptionDAO();
    private final StudentCardProgressDAO progressDAO = new StudentCardProgressDAO();

    private final List<SessionCard> cards = new ArrayList<>();
    private Set<Long> completedIds = new HashSet<>();
    private final Map<Long, PracticeOption> sessionAnswers = new HashMap<>();
    private long studentId;
    private int index;

    private String sectionTitle;
    private String studyTip;

    public String getSectionTitle() { return sectionTitle; }
    public String getStudyTip() { return studyTip; }

    private StudyContent loadContent(String type, long id) throws SQLException {
        return switch (type) {
            case "KANA" -> kanaDAO.findByCardId(id);
            case "VOCABULARY" -> new VocabularyContentDAO().findByCardId(id);
            case "GRAMMAR", "GRAMMER" -> new GrammarContentDAO().findByCardId(id);
            case "KANJI" -> new KanjiContentDAO().findByCardId(id);
            case "READING" -> new ReadingContentDAO().findByCardId(id);
            case "LISTENING" -> new ListeningContentDAO().findByCardId(id);
            default -> throw new IllegalArgumentException("Unsupported section type.");
        };
    }

    public void start(long sectionId, boolean resume) throws SQLException {
        if (!SessionManager.hasRole(UserRole.STUDENT)) {
            throw new IllegalStateException("Student authentication is required.");
        }
        Section section = sectionDAO.findById(sectionId);
        Lesson lesson = section == null ? null : lessonDAO.findById(section.getLessonId());
        if (lesson == null || !lesson.isPublished() || "ASSESSMENT".equals(section.getSectionType())) {
            throw new IllegalArgumentException("This learning section is not available.");
        }

        sectionTitle = section.getTitle();
        studyTip = null;
        Map<Long, SessionCard> learning = new LinkedHashMap<>();
        List<Card> practice = new ArrayList<>();

        for (LearningActivity activity : activityDAO.findBySectionId(sectionId)) {
            if ("STUDY".equals(activity.getActivityType())) {
                studyTip = activity.getDescription();
                for (Card card : cardDAO.findByActivityId(activity.getId())) {
                    StudyContent content = loadContent(section.getSectionType(), card.getId());
                    if (content == null) throw new IllegalStateException("Missing content for " + card.getTitle());
                    List<CardExample> examples = content instanceof KanaContent ? List.of()
                            : new CardExampleDAO().findByCardId(card.getId());
                    learning.put(card.getId(), new SessionCard(card, content, examples, null, List.of()));
                }
            } else if ("PRACTICE".equals(activity.getActivityType())) {
                practice.addAll(cardDAO.findByActivityId(activity.getId()));
            }
        }

        List<SessionCard> batch = new ArrayList<>(learning.values());
        Set<Long> practicedLearningIds = new HashSet<>();
        for (Card card : practice) {
            PracticeQuestion question = questionDAO.findByCardId(card.getId());
            List<PracticeOption> options = optionDAO.findByPracticeCardId(card.getId());
            if (question == null || !learning.containsKey(question.getTargetLearningCardId())
                    || options.size() != 4 || options.stream().filter(PracticeOption::isCorrect).count() != 1) {
                throw new IllegalStateException("Invalid practice card: " + card.getTitle());
            }
            SessionCard source = learning.get(question.getTargetLearningCardId());
            Collections.shuffle(options);
            batch.add(new SessionCard(card, source.content(), List.of(), question, options));
            practicedLearningIds.add(question.getTargetLearningCardId());
        }
        if (learning.isEmpty() || !practicedLearningIds.equals(learning.keySet())) {
            throw new IllegalStateException("This section does not have matching study and practice cards.");
        }

        studentId = SessionManager.getCurrentUser().getId();
        completedIds = progressDAO.findCompletedCardIds(studentId);
        cards.clear();
        cards.addAll(batch);
        sessionAnswers.clear();
        index = 0;
        if (resume) {
            while (index < cards.size() && completedIds.contains(cards.get(index).getCard().getId())) index++;
        }
    }

    public SessionCard getCurrentCard() {
        return isFinished() ? null : cards.get(index);
    }

    public void confirmLearning() throws SQLException {
        requireOwner();
        SessionCard current = getCurrentCard();
        if (current == null || current.isPractice()) throw new IllegalStateException("Not a learning card.");
        progressDAO.completeCard(studentId, current.getCard().getId());
        completedIds.add(current.getCard().getId());
        index++;
    }

    public PracticeOption submitAnswer(long optionId) throws SQLException {
        requireOwner();
        SessionCard current = getCurrentCard();
        if (current == null || !current.isPractice()) throw new IllegalStateException("Not a practice card.");
        long cardId = current.getCard().getId();
        if (sessionAnswers.containsKey(cardId)) return sessionAnswers.get(cardId);
        PracticeOption option = current.getOptions().stream().filter(o -> o.getId() == optionId)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Choose a valid answer."));
        progressDAO.savePracticeAttempt(studentId, option);
        completedIds.add(cardId);
        sessionAnswers.put(cardId, option);
        return option;
    }

    public void nextPractice() {
        requireOwner();
        if (getCurrentCard() == null || !getCurrentCard().isPractice() || getCurrentAnswer() == null) {
            throw new IllegalStateException("Check your answer first.");
        }
        index++;
    }

    public PracticeOption getCurrentAnswer() {
        return isFinished() ? null : sessionAnswers.get(getCurrentCard().getCard().getId());
    }

    public void back() {
        requireOwner();
        if (index > 0) index--;
    }

    private void requireOwner() {
        if (!SessionManager.hasRole(UserRole.STUDENT) || SessionManager.getCurrentUser().getId() != studentId) {
            throw new IllegalStateException("Student session has changed.");
        }
    }

    public boolean isFinished() { return index >= cards.size(); }
    public int getIndex() { return index; }
    public int getTotalCards() { return cards.size(); }
    public long getCompletedCount() {
        return cards.stream().filter(c -> completedIds.contains(c.getCard().getId())).count();
    }
    public int getAnsweredCount() { return sessionAnswers.size(); }
    public long getCorrectCount() {
        return sessionAnswers.values().stream().filter(PracticeOption::isCorrect).count();
    }
    public BigDecimal getEstimatedMinutes() {
        return cards.stream().map(c -> c.getCard().getEstimatedMinutes()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
