package com.tofudev.nori.service;

import com.tofudev.nori.dao.*;
import com.tofudev.nori.dao.MonitoringDAO.Student;
import com.tofudev.nori.util.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class MonitoringService {
    private final MonitoringDAO dao = new MonitoringDAO();

    public record Detail(String overview, List<String> roadmap, List<String> activity,
            List<MonitoringDAO.Attempt> attempts, List<String> weaknesses, List<String> notes,
            List<MonitoringDAO.Task> tasks) {
    }

    // Load the requested detail records.
    public Detail detail(long id) throws SQLException {
        dao.requireStudent(id);
        var today = DailyPlanService.today();
        var days = StreakService.calculate(new StudyDayDAO().studyDays(id), today);
        var profile = new StudentProfileDAO().findByStudentId(id);
        String overview = "Streak " + days.currentLabel() + "  ·  Best " + days.longest() + "  ·  " + days.total()
                + " study days" + "\nFlashcards  ·  " + dao.flashStats(id, today);
        List<String> roadmap = new ArrayList<>();
        if (profile != null && profile.isOnboardingCompleted()) {
            for (var progress : new StudentProgressService().monitoredRoadmap(id)) {
                if (Objects.equals(progress.course().getId(), profile.getSelectedCourseId())) {
                    var exam = ExamPlannerService.calculate(profile, progress, today);
                    overview += "\n" + progress.course().getTitle() + "  ·  " + profile.getDailyGoalMinutes()
                            + " min/day" + "\n" + exam.heading() + "  ·  " + exam.summary();
                    var plan = new DailyPlanDAO().find(id, progress.course().getId(), today);
                    if (plan != null) {
                        long done = plan.entries().stream().filter(DailyPlanDAO.Entry::done).count();
                        long total = plan.entries().stream().filter(e -> e.available() || e.done()).count();
                        overview += "\nToday's plan  ·  " + done + " / " + total + " tasks complete";
                    }
                }
                var accuracy = new StudentProgressDAO().accuracy(id, progress.course().getId());
                roadmap.add(progress.course().getTitle() + "  ·  " + progress.completedLessons() + " / "
                        + progress.lessons().size() + " lessons  ·  " + accuracy.firstCorrect() + " / "
                        + accuracy.firstTotal() + " first answers correct");
                for (var lesson : progress.lessons()) {
                    roadmap.add(lesson.lesson().getTitle() + "  ·  " + lesson.state().label()
                            + (lesson.assessment() == null ? ""
                                    : "  ·  " + lesson.counts().requiredDone() + " / " + lesson.counts().requiredTotal()
                                            + " required cards"));
                    for (var section : lesson.sections())
                        roadmap.add("    " + section.section().getTitle() + "  ·  " + section.counts().done() + " / "
                                + section.counts().total());
                }
            }
        } else
            overview += "\nOnboarding pending";
        var result = new Detail(overview, roadmap, dao.activity(id), dao.attempts(id), dao.weaknesses(id),
                dao.notes(id), dao.assigned(id));
        dao.requireStudent(id);
        return result;
    }

    // Validate and create a teacher account.
    public void createTeacher(String username, String displayName, String password) throws SQLException {
        username = ValidationUtil.normalizeUsername(username);
        if (!ValidationUtil.isValidUsername(username))
            throw new IllegalArgumentException("Use 3–32 letters, digits or underscores for the username.");
        ValidationUtil.isValidDisplayName(displayName);
        ValidationUtil.isValidPassword(password);
        dao.createTeacher(username, displayName.strip(), PasswordUtil.hashPassword(password));
    }

    // Apply the current search and selection filters to the displayed items.
    public static List<Student> filter(List<Student> students, long group, String query, boolean flagged,
            LocalDate today) {
        String term = query.strip().toLowerCase(Locale.ROOT);
        return students.stream()
                .filter(s -> group == -1 || (group == 0 ? s.classId() == null : Objects.equals(s.classId(), group)))
                .filter(s -> !flagged || !s.flags(today).isEmpty())
                .filter(s -> (s.name() + " " + s.username() + " " + s.course() + " " + s.group())
                        .toLowerCase(Locale.ROOT).contains(term))
                .toList();
    }

    // Write the requested CSV output.
    public String export(Set<Long> requested) throws SQLException {
        var rows = dao.roster().stream().filter(s -> requested.contains(s.id())).toList();
        if (rows.isEmpty() || rows.size() != requested.size())
            throw new IllegalStateException("Roster changed. Refresh before exporting.");
        StringBuilder csv = new StringBuilder(
                "\uFEFFUsername,Name,Class,Account,Course,Required completed,Required total,Passed attempts,Submitted attempts,Last activity,Current streak,Best streak,Study days,Attention\r\n");
        LocalDate today = DailyPlanService.today();
        var calendars = dao.calendars();
        for (var s : rows) {
            if (!calendars.containsKey(s.id()))
                throw new IllegalStateException("Class access changed.");
            var streak = StreakService.calculate(calendars.get(s.id()), today);
            csv.append(List
                    .of(s.username(), s.name(), s.group(), s.active() ? "Active" : "Disabled", s.course(), s.done(),
                            s.total(), s.passed(), s.attempts(), Objects.toString(s.lastDay(), ""), streak.current(),
                            streak.longest(), streak.total(), s.flags(today))
                    .stream().map(v -> quote(v.toString())).collect(Collectors.joining(","))).append("\r\n");
        }
        dao.recordReport(requested);
        return csv.toString();
    }

    // Escape a field for inclusion in a CSV report.
    public static String quote(String value) {
        String trimmed = value.stripLeading();
        if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
            value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
