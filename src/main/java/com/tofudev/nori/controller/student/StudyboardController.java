package com.tofudev.nori.controller.student;

import com.tofudev.nori.dao.MonitoringDAO;
import com.tofudev.nori.dao.DailyPlanDAO.Entry;
import com.tofudev.nori.dao.DailyPlanDAO.Plan;
import com.tofudev.nori.service.*;
import com.tofudev.nori.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class StudyboardController {
    private StudentShellController shell;
    private final StudyboardService studyboard = new StudyboardService();
    private final DailyPlanService planner = new DailyPlanService();
    @FXML
    private Label greetingLabel, courseNameLabel, courseSubtitleLabel, courseProgressLabel, dailyGoalLabel,
            examTargetLabel, paceLabel, errorLabel, planDateLabel, planStatusLabel, nextLessonLabel, goalNoteLabel;
    @FXML
    private ProgressBar courseProgressBar, planProgressBar;
    @FXML
    private Button continueButton;
    @FXML
    private Label taskCaption, taskTitle, taskDetail;
    @FXML
    private Spinner<Integer> goalSpinner;
    @FXML
    private VBox taskRows, teacherPanel, teacherRows;
    private final MonitoringDAO monitoring = new MonitoringDAO();

    // Display optional teacher tasks and their completion actions.
    private void loadTeacherTasks() {
        teacherRows.getChildren().clear();
        teacherPanel.setManaged(false);
        teacherPanel.setVisible(false);
        try {
            for (var task : monitoring.myTasks()) {
                Label text = new Label(task.body());
                text.setWrapText(true);
                Label by = new Label(task.author() + (task.due() == null ? "" : "  ·  Due " + task.due()));
                by.getStyleClass().add("muted-text");
                VBox details = new VBox(4, text, by);
                details.setMinWidth(0);
                HBox.setHgrow(details, Priority.ALWAYS);
                Button done = new Button("Mark done");
                done.getStyleClass().add("secondary-button");
                done.setOnAction(event -> {
                    try {
                        monitoring.complete(task.id());
                        refresh();
                    } catch (SQLException | IllegalStateException e) {
                        errorLabel.setText("Could not confirm completion. Refresh to check.");
                    }
                });
                HBox row = new HBox(10, details, done);
                row.setAlignment(Pos.CENTER_LEFT);
                teacherRows.getChildren().add(row);
            }
            teacherPanel.setVisible(!teacherRows.getChildren().isEmpty());
            teacherPanel.setManaged(teacherPanel.isVisible());
        } catch (SQLException | IllegalStateException e) {
            errorLabel.setText("Optional tasks unavailable. Check database script 15.");
        }
    }

    @FXML
    private Label streakLabel, senseiMessage;
    @FXML
    private javafx.scene.canvas.Canvas senseiFace;

    // Handle navigation to the calendar view.
    @FXML
    private void handleCalendar() {
        shell.openProgress();
    }

    // Connect the controller to the shell for navigation.
    public void setShell(StudentShellController shell) {
        this.shell = shell;
    }

    @FXML
    private GridPane goals;
    @FXML
    private VBox dailyGoal, examGoal;

    // Configure responsive goal panels and load the daily plan.
    @FXML
    private void initialize() {
        for (Label note : List.of(goalNoteLabel, errorLabel, taskDetail)) {
            note.managedProperty().bind(note.textProperty().isNotEmpty());
            note.visibleProperty().bind(note.managedProperty());
        }
        continueButton.managedProperty().bind(continueButton.visibleProperty());
        goals.widthProperty().addListener((obs, before, after) -> {
            if ((before.doubleValue() < 650) != (after.doubleValue() < 650))
                arrangeGoals(after.doubleValue() < 650);
        });
        arrangeGoals(true);
        refresh();
    }

    // Stack or align goal panels according to available width.
    private void arrangeGoals(boolean narrow) {
        GridPane.setConstraints(examGoal, narrow ? 0 : 1, narrow ? 1 : 0);
        GridPane.setHgrow(dailyGoal, narrow ? Priority.ALWAYS : Priority.NEVER);
    }

    // Handle navigation to the exam settings view.
    @FXML
    private void handleExamSettings() {
        shell.openExamSettings();
    }

    // Handle navigation to the refresh view.
    @FXML
    private void handleRefresh() {
        refresh();
    }

    // Handle navigation to the open roadmap view.
    @FXML
    private void handleOpenRoadmap() {
        shell.openRoadmap();
    }

    // Continue the current workflow using the selected input.
    @FXML
    private void handleContinue() {
        shell.openDailySession();
    }

    // Save the new daily study goal and refresh the plan.
    @FXML
    private void handleSaveGoal() {
        try {
            planner.changeGoal(goalSpinner.getValue());
            refresh();
        } catch (SQLException | IllegalArgumentException e) {
            errorLabel.setText("Could not save study goal: " + e.getMessage());
        }
    }

    // Load current course progress, daily tasks, exam target and study streak.
    private void refresh() {
        errorLabel.setText("");
        taskRows.getChildren().clear();
        continueButton.setDisable(true);
        continueButton.setVisible(false);
        taskCaption.setText("TODAY’S PLAN");
        taskTitle.setText("Your study plan");
        taskDetail.setText("");
        planProgressBar.setProgress(0);
        planStatusLabel.setText("—");
        goalNoteLabel.setText("");
        paceLabel.setText("");
        try {
            var profile = studyboard.getCurrentProfile();
            var course = studyboard.getSelectedCourse(profile);
            greetingLabel.setText("Welcome back, " + SessionManager.getCurrentUser().getDisplayName() + "!");
            courseNameLabel.setText(course.getTitle());
            boolean fundamentals = "FUNDAMENTALS".equals(course.getCode());
            courseSubtitleLabel.setText("Hiragana, Katakana and special sounds");
            courseSubtitleLabel.setVisible(fundamentals);
            courseSubtitleLabel.setManaged(fundamentals);
            int goal = profile.getDailyGoalMinutes() == null ? 15 : profile.getDailyGoalMinutes();
            dailyGoalLabel.setText(goal + " min/day");
            goalSpinner.setValueFactory(
                    new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 240, Math.max(10, Math.min(240, goal)), 5));
            var progress = new StudentProgressService().course(course.getId());
            int size = progress.lessons().size();
            courseProgressBar.setProgress(size == 0 ? 0 : progress.completedLessons() / (double) size);
            courseProgressLabel.setText(progress.completedLessons() + " / " + size + " lessons completed");
            var next = progress.nextLesson();
            nextLessonLabel.setText(progress.complete() ? "Course complete. Review your material on Roadmap."
                    : next == null ? "No lesson slots available."
                            : next.lesson().getTitle() + " · " + next.state().label());
            var exam = ExamPlannerService.calculate(profile, progress, DailyPlanService.today());
            examTargetLabel.setText(exam.heading());
            paceLabel.setText(exam.summary());
            Plan plan = planner.load(progress);
            planDateLabel.setText(DailyPlanService.today().format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")));
            goalNoteLabel.setText(goal == plan.goal() ? ""
                    : "Today's plan keeps its " + plan.goal() + " min target. New goal applies tomorrow.");
            render(plan);
            loadTeacherTasks();
            var stats = new StreakService().currentStudent();
            streakLabel
                    .setText("Streak  ·  " + stats.currentLabel() + (stats.studiedToday() ? "  ·  Studied today" : ""));
            var active = plan.entries().stream().filter(e -> e.available() && !e.done()).toList();
            boolean finished = active.isEmpty() && plan.entries().stream().anyMatch(Entry::done);
            var tip = StreakService.sensei(stats, finished,
                    active.stream().anyMatch(e -> "DUE".equals(e.task().reason())),
                    active.stream().anyMatch(e -> "WEAK".equals(e.task().reason())));
            senseiMessage.setText(tip.message());
            SenseiFace.draw(senseiFace, tip.mood());
        } catch (SQLException | IllegalArgumentException | IllegalStateException e) {
            errorLabel.setText("Unable to load today's plan. Check database setup (scripts 12–14) and connection.");
            e.printStackTrace();
        }
    }

    // Summarize the daily plan and highlight the next available task group.
    private void render(Plan plan) {
        BigDecimal total = BigDecimal.ZERO, done = BigDecimal.ZERO;
        int available = 0, completed = 0, unavailable = 0;
        List<List<Entry>> groups = new ArrayList<>();
        for (Entry e : plan.entries()) {
            if (e.available() || e.done()) {
                available++;
                total = total.add(e.task().minutes());
            }
            if (e.done()) {
                completed++;
                done = done.add(e.task().minutes());
            } else if (!e.available())
                unavailable++;
            if (groups.isEmpty() || !sameGroup(groups.getLast().getFirst(), e))
                groups.add(new ArrayList<>());
            groups.getLast().add(e);
        }
        planProgressBar.setProgress(total.signum() == 0 ? 0 : done.doubleValue() / total.doubleValue());
        planStatusLabel.setText(completed + " / " + available + " tasks · " + minutes(done) + " / " + minutes(total)
                + " estimated min" + (unavailable > 0 ? " · " + unavailable + " unavailable" : ""));
        var next = DailyPlanService.nextGroup(plan);
        continueButton.setDisable(next.isEmpty());
        continueButton.setVisible(!next.isEmpty());
        if (next.isEmpty()) {
            taskCaption.setText("TODAY’S PLAN");
            taskTitle.setText(available > 0 ? "You’re all caught up" : "Explore your course");
            taskDetail.setText(unavailable > 0 ? "Some tasks are unavailable. You can still browse lessons."
                    : "Pick a lesson to study at your own pace.");
        } else {
            Entry first = next.getFirst();
            String type = first.task().type();
            String action = switch (type) {
            case "STUDY" -> "Study";
            case "PRACTICE" -> "Practice";
            case "REVIEW" -> "Review";
            case "FLASHCARD" -> "Review flashcards";
            default -> "Open assessment";
            };
            BigDecimal duration = next.stream().map(e -> e.task().minutes()).reduce(BigDecimal.ZERO, BigDecimal::add);
            taskCaption.setText("UP NEXT   ·   " + minutes(duration) + " MIN");
            taskTitle.setText(first.lesson());
            taskDetail.setText(
                    Objects.toString(first.section(), type.equals("FLASHCARD") ? "Due for review" : "Lesson assessment")
                            + (type.equals("ASSESSMENT") ? "  ·  15 questions"
                                    : "  ·  " + next.size() + (next.size() == 1 ? " card" : " cards")));
            continueButton.setText(action + "  →");
        }
        for (var group : groups) {
            Entry first = group.getFirst();
            String title = switch (first.task().type()) {
            case "STUDY" -> "Study";
            case "PRACTICE" -> "Practice";
            case "REVIEW", "FLASHCARD" -> "Review";
            default -> "Assessment";
            };
            String reason = switch (first.task().reason()) {
            case "CARRY" -> "Carried forward";
            case "DUE" -> "Due review";
            case "REVISION" -> "Final revision";
            case "WEAK" -> "Previous mistakes";
            default -> "New material";
            };
            long finished = group.stream().filter(Entry::done).count();
            long blocked = group.stream().filter(e -> !e.done() && !e.available()).count();
            BigDecimal estimate = group.stream().map(e -> e.task().minutes()).reduce(BigDecimal.ZERO, BigDecimal::add);
            Label heading = new Label(title + " · " + Objects.toString(first.section(), first.lesson()));
            heading.setWrapText(true);
            heading.getStyleClass().add("plan-summary");
            Label detail = new Label((first.section() == null ? "" : first.lesson() + " · ")
                    + ("NEW".equals(first.task().reason()) ? "" : reason + " · ") + finished + " / " + group.size()
                    + " done · " + minutes(estimate) + " min" + (blocked > 0 ? " · " + blocked + " unavailable" : ""));
            detail.setWrapText(true);
            detail.getStyleClass().add("muted-text");
            VBox info = new VBox(4, heading, detail);
            info.setMinWidth(0);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label state = new Label(finished == group.size() ? "Completed"
                    : blocked == group.size() ? "Unavailable"
                            : group.stream().anyMatch(next::contains) ? "Up next" : "Pending");
            state.getStyleClass().add(finished == group.size() ? "done-state"
                    : group.stream().anyMatch(next::contains) ? "next-state" : "muted-text");
            boolean active = group.stream().anyMatch(next::contains);
            Label step = new Label(finished == group.size() ? "✓" : String.valueOf(taskRows.getChildren().size() + 1));
            step.getStyleClass().add("step-marker");
            HBox row = new HBox(12, step, info, state);
            if (active)
                row.getStyleClass().add("current-step");
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("section-row");
            taskRows.getChildren().add(row);
        }
        if (plan.entries().isEmpty())
            taskRows.getChildren()
                    .add(new Label("No assigned work today. Browse available lessons or return tomorrow for reviews."));
        else if (next.isEmpty())
            taskRows.getChildren()
                    .add(new Label(unavailable > 0 ? "Available tasks finished. Some content is unavailable."
                            : "Today's plan is complete!"));
    }

    // Check whether adjacent tasks share the same activity and reason.
    private boolean sameGroup(Entry a, Entry b) {
        return Objects.equals(a.sectionId(), b.sectionId()) && a.task().lessonId() == b.task().lessonId()
                && a.task().type().equals(b.task().type()) && a.task().reason().equals(b.task().reason());
    }

    // Display estimated minutes without unnecessary decimal zeros.
    private String minutes(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
