package com.tofudev.nori.service;

import com.tofudev.nori.dao.DailyPlanDAO;
import com.tofudev.nori.dao.FlashcardDAO;
import com.tofudev.nori.dao.DailyPlanDAO.*;
import com.tofudev.nori.model.StudentProfile;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class DailyPlanService {
    private final DailyPlanDAO dao = new DailyPlanDAO();

    // Use Myanmar local time to determine the current study day.
    public static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Yangon"));
    }

    public static final BigDecimal ASSESSMENT_MINUTES = BigDecimal.valueOf(15);

    // Reuse today's saved plan or generate one from progress and the student's goal.
    public Plan load(StudentProgressService.CourseProgress progress) throws SQLException {
        StudentProfile profile = new StudyboardService().getCurrentProfile();
        long student = profile.getStudentId(), course = progress.course().getId();
        if (!Objects.equals(profile.getSelectedCourseId(), course))
            throw new IllegalArgumentException("Select your current course.");
        LocalDate date = today();
        // Keep today’s assignments stable across sign-ins.
        Plan existing = dao.find(student, course, date);
        if (existing != null)
            return existing;
        int goal = profile.getDailyGoalMinutes() == null ? 15 : Math.max(1, profile.getDailyGoalMinutes());
        var next = progress.nextLesson();
        Long nextId = next == null || next.assessment() == null ? null : next.lesson().getId();
        boolean assessment = nextId != null && next.assessment().canStart() && !next.complete();
        Set<Long> sections = new LinkedHashSet<>();
        if (nextId != null)
            for (var section : next.sections()) {
                if (section.section().isRequired() && section.counts().total() == 0)
                    break;
                sections.add(section.section().getId());
            }
        var cards = dao.cards(student, course);
        List<Task> tasks = choose(date, goal, nextId, assessment, sections, cards, dao.previous(student, course, date),
                new FlashcardDAO().dueIds(student, date));
        if (ExamPlannerService.inRevision(profile, date)
                && progress.course().getCode().equals(profile.getExamLevel())) {
            tasks = addRevision(tasks, cards, date, goal);
        }
        return dao.create(student, course, date, goal, tasks);
    }

    // Fill spare time with previously answered questions without displacing required work.
    public static List<Task> addRevision(List<Task> tasks, List<CardInfo> cards, LocalDate date, int goal) {
        List<Task> result = new ArrayList<>(tasks);
        BigDecimal spare = BigDecimal.valueOf(goal);
        Set<Long> assigned = new HashSet<>();
        for (Task task : tasks) {
            spare = spare.subtract(task.minutes());
            if (!task.type().equals("FLASHCARD"))
                assigned.add(task.cardId());
        }
        for (var card : cards.stream()
                .filter(c -> c.sourceDone() && c.lastAttempt() != null && c.lastAttempt().isBefore(date))
                .sorted(Comparator.comparing(CardInfo::lastAttempt).thenComparingLong(CardInfo::id)).toList()) {
            if (card.minutes().compareTo(spare) > 0 || !assigned.add(card.id()))
                continue;
            result.add(new Task("REVIEW", card.lessonId(), card.id(), date, card.minutes(), "REVISION"));
            spare = spare.subtract(card.minutes());
        }
        return List.copyOf(result);
    }

    // Prioritize unfinished work, reviews and sequential learning within the time goal.
    public static List<Task> choose(LocalDate date, int goal, Long next, boolean assessment, Set<Long> sections,
            List<CardInfo> cards, List<Entry> previous) {
        return choose(date, goal, next, assessment, sections, cards, previous, List.of());
    }

    // Prioritize unfinished work, reviews and sequential learning within the time goal.
    public static List<Task> choose(LocalDate date, int goal, Long next, boolean assessment, Set<Long> sections,
            List<CardInfo> cards, List<Entry> previous, List<Long> dueFlashcards) {
        Map<Long, CardInfo> byId = new HashMap<>();
        cards.forEach(c -> byId.put(c.id(), c));
        Set<Long> neededSources = new HashSet<>();
        for (CardInfo c : cards)
            if (c.required() && !c.done() && c.sourceId() != null)
                neededSources.add(c.sourceId());
        List<Task> ordered = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Set<Long> plannedStudy = new HashSet<>();
        for (Entry e : previous) {
            Task t = e.task();
            if (e.done() || !e.available())
                continue;
            CardInfo c = t.cardId() == null ? null : byId.get(t.cardId());
            boolean eligible = switch (t.type()) {
            case "ASSESSMENT" -> assessment && Objects.equals(next, t.lessonId());
            case "REVIEW" -> !t.reason().equals("REVISION") && c != null && c.sourceDone() && c.lastAttempt() != null;
            default -> c != null && !c.done() && Objects.equals(next, c.lessonId()) && sections.contains(c.sectionId())
                    && (c.type().equals("STUDY") || c.sourceDone() || plannedStudy.contains(c.sourceId()));
            };
            if (eligible && seen.add(t.key())) {
                ordered.add(new Task(t.type(), t.lessonId(), t.cardId(), t.origin(), t.minutes(), "CARRY"));
                if (t.type().equals("STUDY"))
                    plannedStudy.add(t.cardId());
            }
        }
        // Personal cards have their own ID space. Unrated cards remain due across days.
        for (long id : dueFlashcards) {
            add(ordered, seen, new Task("FLASHCARD", 0, id, date, new BigDecimal("0.50"), "DUE"));
        }
        // Reviews become due after 7 days for correct answers, 3 for incorrect answers;
        // earlier incorrect answers (at least one day old) are weak-area practice.
        List<CardInfo> review = cards.stream()
                .filter(c -> c.lastAttempt() != null && c.sourceDone() && c.lastAttempt().isBefore(date))
                .sorted(Comparator.comparing(CardInfo::lastAttempt).thenComparingLong(CardInfo::id)).toList();
        for (boolean due : new boolean[] { true, false })
            for (CardInfo c : review) {
                long age = ChronoUnit.DAYS.between(c.lastAttempt(), date);
                boolean isDue = age >= (Boolean.TRUE.equals(c.correct()) ? 7 : 3);
                if (due ? isDue : !isDue && Boolean.FALSE.equals(c.correct()))
                    add(ordered, seen,
                            new Task("REVIEW", c.lessonId(), c.id(), date, c.minutes(), due ? "DUE" : "WEAK"));
            }
        if (next != null) {
            if (assessment)
                add(ordered, seen, new Task("ASSESSMENT", next, null, date, ASSESSMENT_MINUTES, "NEW"));
            else
                for (CardInfo c : cards) {
                    if (c.done() || !Objects.equals(next, c.lessonId()) || !sections.contains(c.sectionId())
                            || (!c.required() && !neededSources.contains(c.id())))
                        continue;
                    if (c.type().equals("PRACTICE") && !c.sourceDone() && !plannedStudy.contains(c.sourceId()))
                        continue;
                    add(ordered, seen, new Task(c.type(), c.lessonId(), c.id(), date, c.minutes(), "NEW"));
                    if (c.type().equals("STUDY"))
                        plannedStudy.add(c.id());
                }
        }
        List<Task> selected = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Task task : ordered) {
            if (!selected.isEmpty() && total.add(task.minutes()).compareTo(BigDecimal.valueOf(goal)) > 0)
                break;
            selected.add(task);
            total = total.add(task.minutes());
        }
        return List.copyOf(selected);
    }

    // Add a task only if its unique key is not already planned.
    private static void add(List<Task> tasks, Set<String> seen, Task task) {
        if (seen.add(task.key()))
            tasks.add(task);
    }

    // Select the next contiguous group of available unfinished tasks.
    public static List<Entry> nextGroup(Plan plan) {
        List<Entry> result = new ArrayList<>();
        for (Entry e : plan.entries()) {
            if (e.done() || !e.available())
                continue;
            if (!result.isEmpty()) {
                Entry first = result.getFirst();
                if (!Objects.equals(first.sectionId(), e.sectionId()) || !first.task().type().equals(e.task().type())
                        || !first.task().reason().equals(e.task().reason()) || first.task().cardId() == null)
                    break;
            }
            result.add(e);
        }
        return List.copyOf(result);
    }

    // Load the current student's plan and find the next task group.
    public List<Entry> currentGroup() throws SQLException {
        var profile = new StudyboardService().getCurrentProfile();
        var progress = new StudentProgressService().course(profile.getSelectedCourseId());
        return nextGroup(load(progress));
    }

    // Save a new daily time goal for future plans.
    public void changeGoal(int goal) throws SQLException {
        if (goal < 10 || goal > 240)
            throw new IllegalArgumentException("Choose 10–240 minutes.");
        dao.updateGoal(new StudyboardService().getCurrentProfile().getStudentId(), goal);
    }

}
