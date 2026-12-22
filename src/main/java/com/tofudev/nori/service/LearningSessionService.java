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
    private final StudyContentService contentService = new StudyContentService();
    private final PracticeQuestionDAO questionDAO = new PracticeQuestionDAO();
    private final PracticeOptionDAO optionDAO = new PracticeOptionDAO();
    private final StudentCardProgressDAO progressDAO = new StudentCardProgressDAO();

    private final PracticeGradingService grading = new PracticeGradingService();
    private final List<SessionCard> cards = new ArrayList<>();
    private Set<Long> completedIds = new HashSet<>();
    private Set<Long> completedBeforeResume = Set.of();
    private final Map<Long, PracticeOption> sessionAnswers = new HashMap<>();
    private long studentId;
    private int index;
    private final PracticeBatchDAO batches = new PracticeBatchDAO();
    private PracticeBatchDAO.Batch batch;
    private final Map<Long, Integer> batchPositions = new HashMap<>();

    private String sectionTitle;
    private String studyTip;

    // Return the section title.
    public String getSectionTitle() {
        return sectionTitle;
    }

    // Return the study tip.
    public String getStudyTip() {
        return studyTip;
    }

    // Load a published section with linked study and practice cards, skipping completed cards when resuming.
    public void start(long sectionId, boolean resume) throws SQLException {
        if (!SessionManager.hasRole(UserRole.STUDENT)) {
            throw new IllegalStateException("Student authentication is required.");
        }
        Section section = sectionDAO.findById(sectionId);
        Lesson lesson = section == null ? null : lessonDAO.findById(section.getLessonId());
        if (lesson == null || !lesson.isPublished() || "ASSESSMENT".equals(section.getSectionType())) {
            throw new IllegalArgumentException("This learning section is not available.");
        }

        batch = null;
        batchPositions.clear();
        sectionTitle = section.getTitle();
        studyTip = null;
        Map<Long, SessionCard> learning = new LinkedHashMap<>();
        List<Card> practice = new ArrayList<>();

        for (LearningActivity activity : activityDAO.findBySectionId(sectionId)) {
            if ("STUDY".equals(activity.getActivityType())) {
                studyTip = activity.getDescription();
                for (Card card : cardDAO.findByActivityId(activity.getId())) {
                    StudyContent content = contentService.load(section.getSectionType(), card.getId());
                    if (content == null)
                        throw new IllegalStateException("Missing content for " + card.getTitle());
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
            if (question == null || !learning.containsKey(question.getTargetLearningCardId())) {
                throw new IllegalStateException("Invalid practice card: " + card.getTitle());
            }
            grading.validate(question, options);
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
        completedBeforeResume = resume ? Set.copyOf(completedIds) : Set.of();
        index = 0;
        skipPreviouslyCompleted();
    }

    // A daily session is bounded to the currently assigned group; reviews intentionally
    // answer already completed practice cards again, without reopening a practice batch.
    public void startDaily(List<DailyPlanDAO.Entry> entries) throws SQLException {
        if (!SessionManager.hasRole(UserRole.STUDENT) || entries.isEmpty())
            throw new IllegalStateException("No daily cards available.");
        studentId = SessionManager.getCurrentUser().getId();
        Set<Long> known = progressDAO.findCompletedCardIds(studentId);
        cards.clear();
        sessionAnswers.clear();
        batchPositions.clear();
        batch = null;
        completedIds = new HashSet<>();
        completedBeforeResume = Set.of();
        index = 0;
        sectionTitle = "Daily plan · " + entries.getFirst().section();
        studyTip = null;
        for (var entry : entries) {
            if (entry.done() || !entry.available() || entry.task().cardId() == null)
                throw new IllegalArgumentException("Daily task changed.");
            Card card = cardDAO.findById(entry.task().cardId());
            Section section = sectionDAO.findById(entry.sectionId());
            if (card == null || section == null)
                throw new IllegalStateException("Daily card is unavailable.");
            if (entry.task().type().equals("STUDY")) {
                StudyContent content = contentService.load(section.getSectionType(), card.getId());
                if (content == null)
                    throw new IllegalStateException("Missing study content.");
                List<CardExample> examples = content instanceof KanaContent ? List.of()
                        : new CardExampleDAO().findByCardId(card.getId());
                cards.add(new SessionCard(card, content, examples, null, List.of()));
            } else {
                PracticeQuestion question = questionDAO.findByCardId(card.getId());
                if (question == null || !known.contains(question.getTargetLearningCardId()))
                    throw new IllegalStateException("Study the linked card first.");
                cards.add(loadPracticeCard(card.getId(), section.getSectionType()));
            }
        }
    }

    // Advance past cards that were complete before the resumed session.
    private void skipPreviouslyCompleted() {
        while (index < cards.size() && completedBeforeResume.contains(cards.get(index).getCard().getId()))
            index++;
    }

    // Check whether an earlier card is available in this session.
    public boolean canGoBack() {
        for (int i = index - 1; i >= 0; i--)
            if (!completedBeforeResume.contains(cards.get(i).getCard().getId()))
                return true;
        return false;
    }

    // Resume an open batch or select questions for the chosen practice mode.
    public void startPractice(PracticeMode mode) throws SQLException {
        if (!SessionManager.hasRole(UserRole.STUDENT))
            throw new IllegalStateException("Student authentication is required.");
        studentId = SessionManager.getCurrentUser().getId();
        batch = batches.open(studentId);
        if (batch == null) {
            if (mode == null)
                throw new IllegalStateException("No unfinished practice batch.");
            List<PracticeBatchDAO.Candidate> candidates = batches.candidates(studentId);
            List<PracticeBatchDAO.Candidate> eligible = new ArrayList<>();
            for (var candidate : candidates) {
                if (mode == PracticeMode.UNANSWERED && candidate.latestCorrect() != null)
                    continue;
                if (mode == PracticeMode.MISTAKES && !Boolean.FALSE.equals(candidate.latestCorrect()))
                    continue;
                if (mode == PracticeMode.REVIEW && candidate.latestCorrect() == null)
                    continue;
                eligible.add(candidate);
            }
            if (mode != PracticeMode.UNANSWERED)
                Collections.shuffle(eligible);
            if (eligible.isEmpty())
                throw new IllegalStateException("No eligible questions yet.");
            List<Long> ids = eligible.stream().limit(PracticeBatchDAO.BATCH_SIZE)
                    .map(PracticeBatchDAO.Candidate::cardId).toList();
            // Validate the complete batch before creating a persistent record.
            for (var candidate : eligible.stream().limit(PracticeBatchDAO.BATCH_SIZE).toList())
                loadPracticeCard(candidate.cardId(), candidate.sectionType());
            batch = batches.create(studentId, mode, ids);
        }
        completedBeforeResume = Set.of();
        sectionTitle = batch.mode().getTitle();
        cards.clear();
        completedIds = new HashSet<>();
        sessionAnswers.clear();
        batchPositions.clear();
        int expectedPosition = 1;
        for (var item : batches.items(studentId, batch.id())) {
            if (item.position() != expectedPosition++)
                throw new IllegalStateException("A question is no longer available. End this batch from Practice.");
            SessionCard card = loadPracticeCard(item.cardId(), item.sectionType());
            cards.add(card);
            batchPositions.put(item.cardId(), item.position());
            if (item.selectedId() != null) {
                PracticeOption option = grading.grade(card, item.selectedId());
                sessionAnswers.put(item.cardId(), new PracticeOption(option.getId(), option.getPracticeCardId(),
                        option.getOptionText(), Boolean.TRUE.equals(item.correct())));
                completedIds.add(item.cardId());
            }
        }
        if (cards.isEmpty() || cards.size() != batches.itemCount(studentId, batch.id()))
            throw new IllegalStateException("A question is no longer available. End this batch from Practice.");
        index = 0;
        while (index < cards.size() && completedIds.contains(cards.get(index).getCard().getId()))
            index++;
        if (isFinished())
            batches.finish(studentId, batch.id());
    }

    // Load a question, its source study content and answer options.
    private SessionCard loadPracticeCard(long cardId, String sectionType) throws SQLException {
        Card card = cardDAO.findById(cardId);
        PracticeQuestion question = questionDAO.findByCardId(cardId);
        List<PracticeOption> options = optionDAO.findByPracticeCardId(cardId);
        grading.validate(question, options);
        StudyContent content = contentService.load(sectionType, question.getTargetLearningCardId());
        if (card == null || content == null)
            throw new IllegalStateException("Practice content is missing.");
        Collections.shuffle(options);
        return new SessionCard(card, content, List.of(), question, options);
    }

    // Report whether progress belongs to a saved practice batch.
    public boolean isPracticeBatch() {
        return batch != null;
    }

    // Return the card at the current session position.
    public SessionCard getCurrentCard() {
        return isFinished() ? null : cards.get(index);
    }

    // Save the current study card as completed and advance the session.
    public void confirmLearning() throws SQLException {
        requireOwner();
        SessionCard current = getCurrentCard();
        if (current == null || current.isPractice())
            throw new IllegalStateException("Not a learning card.");
        progressDAO.completeCard(studentId, current.getCard().getId());
        completedIds.add(current.getCard().getId());
        index++;
        skipPreviouslyCompleted();
    }

    // Grade the selected option, save the attempt and update session progress.
    public PracticeOption submitAnswer(long optionId) throws SQLException {
        requireOwner();
        SessionCard current = getCurrentCard();
        if (current == null || !current.isPractice())
            throw new IllegalStateException("Not a practice card.");
        long cardId = current.getCard().getId();
        // Return the saved choice instead of recording duplicate attempts.
        if (sessionAnswers.containsKey(cardId))
            return sessionAnswers.get(cardId);
        PracticeOption option = grading.grade(current, optionId);
        if (batch != null)
            batches.answer(studentId, batch.id(), batchPositions.get(cardId), option);
        else
            progressDAO.savePracticeAttempt(studentId, option);
        completedIds.add(cardId);
        sessionAnswers.put(cardId, option);
        return option;
    }

    // Advance after the current answer has been checked.
    public void nextPractice() throws SQLException {
        requireOwner();
        if (getCurrentCard() == null || !getCurrentCard().isPractice() || getCurrentAnswer() == null) {
            throw new IllegalStateException("Check your answer first.");
        }
        if (batch != null && index == cards.size() - 1)
            batches.finish(studentId, batch.id());
        index++;
        skipPreviouslyCompleted();
    }

    // Return the recorded answer for the current practice card.
    public PracticeOption getCurrentAnswer() {
        return isFinished() ? null : sessionAnswers.get(getCurrentCard().getCard().getId());
    }

    // Move to the previous eligible card without undoing saved progress.
    public void back() {
        requireOwner();
        for (int i = index - 1; i >= 0; i--) {
            if (!completedBeforeResume.contains(cards.get(i).getCard().getId())) {
                index = i;
                return;
            }
        }
    }

    // Ensure the session still belongs to the signed-in student.
    private void requireOwner() {
        if (!SessionManager.hasRole(UserRole.STUDENT) || SessionManager.getCurrentUser().getId() != studentId) {
            throw new IllegalStateException("Student session has changed.");
        }
    }

    // Report whether the session has reached the end of its cards.
    public boolean isFinished() {
        return index >= cards.size();
    }

    // Return the index.
    public int getIndex() {
        return index;
    }

    // Return the total cards.
    public int getTotalCards() {
        return cards.size();
    }

    // Count completed cards in the session.
    public long getCompletedCount() {
        return cards.stream().filter(c -> completedIds.contains(c.getCard().getId())).count();
    }

    // Count practice questions answered in the session.
    public int getAnsweredCount() {
        return sessionAnswers.size();
    }

    // Count answers graded correct in this session.
    public long getCorrectCount() {
        return sessionAnswers.values().stream().filter(PracticeOption::isCorrect).count();
    }

    // Calculate the estimated time for the session.
    public BigDecimal getEstimatedMinutes() {
        return cards.stream().map(c -> c.getCard().getEstimatedMinutes()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
