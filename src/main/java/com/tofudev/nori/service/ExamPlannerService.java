package com.tofudev.nori.service;

import com.tofudev.nori.dao.LessonAssessmentDAO;
import com.tofudev.nori.dao.StudentProfileDAO;
import com.tofudev.nori.model.StudentProfile;
import com.tofudev.nori.service.StudentProgressService.CourseProgress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public class ExamPlannerService {
    public static final List<String> LEVELS = List.of("N5", "N4", "N3", "N2", "N1");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public enum Status {
        NO_TARGET("No exam planned"), ON_TRACK("On track"), BEHIND_SCHEDULE("Behind schedule"),
        REVISION_PHASE("Final revision"), CURRICULUM_COMPLETED("Curriculum complete"),
        ESTIMATE_UNAVAILABLE("Estimate unavailable"), COURSE_UNAVAILABLE("Course coming soon"),
        EXAM_TODAY("Exam today"), EXPIRED("Exam date passed");

        public final String label;

        // Initialize status with the supplied values.
        Status(String label) {
            this.label = label;
        }
    }

    public record Plan(Status status, String level, LocalDate exam, long daysLeft, LocalDate revisionStart,
            long learningDays, BigDecimal remainingMinutes, Integer requiredMinutes, LocalDate finish, String advice) {
        // Format the exam plan heading.
        public String heading() {
            if (exam == null)
                return status.label;
            String countdown = daysLeft < 0 ? "Date passed"
                    : daysLeft == 0 ? "Today" : daysLeft == 1 ? "1 day left" : daysLeft + " days left";
            return "JLPT " + level + "  ·  " + exam.format(DISPLAY) + "  ·  " + countdown;
        }

        // Format the estimated remaining study workload.
        public String workload(CourseProgress progress) {
            if (progress.publishedLessons() == 0)
                return progress.course().getTitle() + "  ·  No published workload yet";
            if (remainingMinutes == null) {
                return progress.course().getTitle() + "  ·  "
                        + progress.remainingMinutes().stripTrailingZeros().toPlainString()
                        + " min of published required cards remaining";
            }
            return progress.course().getTitle() + "  ·  " + remainingMinutes.stripTrailingZeros().toPlainString()
                    + " min remaining across published cards and assessments";
        }

        // Format the current study or exam progress summary.
        public String summary() {
            if (exam == null || daysLeft <= 0)
                return advice;
            String schedule = learningDays > 0
                    ? learningDays + (learningDays == 1 ? " study day" : " study days") + " until revision on "
                            + revisionStart.format(DISPLAY)
                    : "Revision began " + revisionStart.format(DISPLAY);
            String forecast = finish == null ? ""
                    : "\nEstimated finish " + finish.format(DISPLAY)
                            + (requiredMinutes == null ? "" : "  ·  " + requiredMinutes + " min/day needed");
            return status.label + "  ·  " + schedule + forecast + "\n" + advice;
        }
    }

    // Check the exam target date, level and revision settings.
    public static void validate(String level, LocalDate exam, int weeks, LocalDate today) {
        if (level == null || !LEVELS.contains(level))
            throw new IllegalArgumentException("Choose a JLPT level.");
        if (exam == null || exam.isBefore(today))
            throw new IllegalArgumentException("Choose today or a future exam date.");
        if (weeks < 1 || weeks > 12)
            throw new IllegalArgumentException("Reserve 1 to 12 weeks for revision.");
    }

    // Validate and persist the student's exam target.
    public void save(String level, LocalDate exam, int weeks) throws SQLException {
        validate(level, exam, weeks, DailyPlanService.today());
        var profile = new StudyboardService().getCurrentProfile();
        new StudentProfileDAO().updateExam(profile.getStudentId(), level, exam, weeks);
    }

    // Clear the student's exam target.
    public void remove() throws SQLException {
        var profile = new StudyboardService().getCurrentProfile();
        new StudentProfileDAO().updateExam(profile.getStudentId(), null, null, 4);
    }

    // Check whether the current date falls inside the configured revision period.
    public static boolean inRevision(StudentProfile p, LocalDate today) {
        return Boolean.TRUE.equals(p.getHasExamTarget()) && p.getExamDate() != null && today.isBefore(p.getExamDate())
                && !today.isBefore(p.getExamDate().minusWeeks(p.getRevisionWeeks()));
    }

    // Estimate study workload and pace from remaining content and the exam date.
    public static Plan calculate(StudentProfile p, CourseProgress progress, LocalDate today) {
        if (!Boolean.TRUE.equals(p.getHasExamTarget()) || p.getExamDate() == null || p.getExamLevel() == null)
            return new Plan(Status.NO_TARGET, null, null, 0, null, 0, null, null, null,
                    "Set an exam date to plan your revision.");
        LocalDate exam = p.getExamDate();
        LocalDate revision = exam.minusWeeks(p.getRevisionWeeks());
        long left = ChronoUnit.DAYS.between(today, exam);
        long days = Math.max(0, ChronoUnit.DAYS.between(today, revision));
        String level = p.getExamLevel();
        Integer pace = null;
        LocalDate finish = null;
        BigDecimal work = null;
        Status status;
        String advice;
        if (left < 0) {
            status = Status.EXPIRED;
            advice = "Choose a new exam date or remove this target. Your learning history is saved.";
        } else if (left == 0) {
            status = Status.EXAM_TODAY;
            advice = "Your exam is today. Your regular study plan is still available.";
        } else if (!"N5".equals(level)) {
            status = Status.COURSE_UNAVAILABLE;
            advice = "The " + level + " course is coming soon. Only the countdown is available.";
        } else if (!level.equals(progress.course().getCode())) {
            status = Status.ESTIMATE_UNAVAILABLE;
            advice = "Viewing " + progress.course().getTitle() + ". Its workload cannot predict JLPT " + level
                    + " completion.";
        } else {
            long exams = progress.lessons().stream().filter(l -> l.assessment() != null && !l.assessment().passed())
                    .count();
            work = progress.remainingMinutes()
                    .add(DailyPlanService.ASSESSMENT_MINUTES.multiply(BigDecimal.valueOf(exams)));
            boolean incomplete = progress.lessons().isEmpty() || progress.lessons().stream()
                    .anyMatch(l -> l.assessment() == null || !l.assessment().published() || l.counts().total() == 0
                            || (!l.assessment().passed() && l.assessment().bankSize() < LessonAssessmentDAO.MIN_BANK)
                            || (!l.assessment().requiredComplete()
                                    && l.counts().requiredDone() == l.counts().requiredTotal()));
            if (progress.complete()) {
                status = Status.CURRICULUM_COMPLETED;
                advice = "All required lessons passed. Review past mistakes and practise recall.";
            } else if (incomplete || p.getDailyGoalMinutes() == null || p.getDailyGoalMinutes() <= 0) {
                status = Status.ESTIMATE_UNAVAILABLE;
                advice = "Only published work is measurable. A full forecast needs all lessons, assessments and a daily goal.";
            } else {
                int goal = p.getDailyGoalMinutes();
                long sessions = work.divide(BigDecimal.valueOf(goal), 0, RoundingMode.CEILING).longValueExact();
                // Today counts as the first study day. The first revision day is excluded.
                finish = today.plusDays(Math.max(0, sessions - 1));
                if (days == 0) {
                    status = Status.REVISION_PHASE;
                    advice = "Required work remains. Review mistakes and finish outstanding lessons.";
                } else {
                    pace = work.divide(BigDecimal.valueOf(days), 0, RoundingMode.CEILING).intValueExact();
                    status = pace > goal ? Status.BEHIND_SCHEDULE : Status.ON_TRACK;
                    advice = pace > 240 ? "The required pace exceeds the 240-minute goal limit. Consider a later exam."
                            : pace > goal
                                    ? "Your goal is " + goal
                                            + " min/day. Consider adjusting your study time or exam date."
                                    : "Your " + goal + " min/day goal covers the estimated workload.";
                }
            }
        }
        return new Plan(status, level, exam, left, revision, days, work, pace, finish, advice);
    }
}
