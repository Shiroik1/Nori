package com.tofudev.nori.controller.student;

import com.tofudev.nori.dao.CourseDAO;
import com.tofudev.nori.model.*;
import com.tofudev.nori.service.StudentProgressService;
import com.tofudev.nori.service.StudentProgressService.*;
import com.tofudev.nori.service.StudyboardService;
import com.tofudev.nori.service.StreakService;
import java.time.YearMonth;
import java.util.Locale;
import com.tofudev.nori.service.ExamPlannerService;
import com.tofudev.nori.service.DailyPlanService;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class ProgressController {
    @FXML
    private ComboBox<Course> courseBox;
    @FXML
    private Label streakSummary, monthLabel;
    @FXML
    private GridPane calendar;
    @FXML
    private Button nextMonth, previousMonth;
    private StreakService.Stats stats;
    private YearMonth month;
    private YearMonth firstMonth;

    // Move the activity calendar to the previous month.
    @FXML
    private void handlePreviousMonth() {
        month = month.minusMonths(1);
        renderCalendar();
    }

    // Move the activity calendar to the next month.
    @FXML
    private void handleNextMonth() {
        month = month.plusMonths(1);
        renderCalendar();
    }

    // Display the study-day calendar and highlight recorded activity.
    private void renderCalendar() {
        monthLabel.setText(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)));
        previousMonth.setDisable(!month.isAfter(firstMonth));
        nextMonth.setDisable(!month.isBefore(YearMonth.from(stats.today())));
        calendar.getChildren().clear();
        String[] headers = { "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun" };
        for (int i = 0; i < 7; i++) {
            var label = new Label(headers[i]);
            label.getStyleClass().add("muted-text");
            GridPane.setHalignment(label, javafx.geometry.HPos.CENTER);
            calendar.add(label, i, 0);
        }
        int start = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 1; i <= month.lengthOfMonth(); i++) {
            var day = month.atDay(i);
            Label cell = new Label(String.valueOf(i));
            cell.setMaxWidth(Double.MAX_VALUE);
            cell.setAlignment(Pos.CENTER);
            cell.getStyleClass().add("calendar-day");
            boolean active = stats.days().contains(day);
            if (active)
                cell.getStyleClass().add("calendar-studied");
            if (day.equals(stats.today()))
                cell.getStyleClass().add("calendar-today");
            if (day.isAfter(stats.today()))
                cell.setOpacity(0.42);
            String description = day
                    + (active ? " · Studied" : day.isAfter(stats.today()) ? " · Upcoming" : " · No activity");
            cell.setAccessibleText(description);
            cell.setTooltip(new Tooltip(description));
            int offset = start + i - 1;
            calendar.add(cell, offset % 7, 1 + offset / 7);
        }
    }

    @FXML
    private Label courseStatus;
    @FXML
    private Label examHeading, examSummary, examWorkload;

    // Handle navigation to the exam settings view.
    @FXML
    private void handleExamSettings() {
        shell.openExamSettings();
    }

    @FXML
    private Label lessonValue;
    @FXML
    private Label studyValue;
    @FXML
    private Label practiceValue;
    @FXML
    private Label requiredValue;
    @FXML
    private ProgressBar requiredBar;
    @FXML
    private Label accuracyValue;
    @FXML
    private Label accuracyDetail;
    @FXML
    private Label workloadValue;
    @FXML
    private Label workloadDetail;
    @FXML
    private VBox categoryRows;
    @FXML
    private VBox lessonRows;
    @FXML
    private VBox activityRows;
    @FXML
    private Label errorLabel;
    private StudentShellController shell;
    private final StudentProgressService service = new StudentProgressService();

    // Connect the controller to the shell for navigation.
    public void setShell(StudentShellController shell) {
        this.shell = shell;
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        try {
            var profile = new StudyboardService().getCurrentProfile();
            stats = new StreakService().currentStudent();
            month = YearMonth.from(stats.today());
            firstMonth = YearMonth
                    .from(stats.days().stream().min(java.time.LocalDate::compareTo).orElse(stats.today()));
            streakSummary.setText("Current streak  " + stats.currentLabel() + "     ·     Longest  " + stats.longest()
                    + "     ·     Total study days  " + stats.total());
            for (int i = 0; i < 7; i++) {
                var column = new ColumnConstraints();
                column.setPercentWidth(100.0 / 7);
                calendar.getColumnConstraints().add(column);
            }
            renderCalendar();
            courseBox.getItems().setAll(new CourseDAO().findSelectableCourses());
            Course selected = courseBox.getItems().stream()
                    .filter(c -> Long.valueOf(c.getId()).equals(profile.getSelectedCourseId())).findFirst()
                    .orElse(courseBox.getItems().isEmpty() ? null : courseBox.getItems().getFirst());
            courseBox.setValue(selected);
            courseBox.valueProperty().addListener((obs, old, current) -> refresh());
            refresh();
        } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
            showError(e);
        }
    }

    // Reload saved data and update the controls.
    private void refresh() {
        clear();
        Course selected = courseBox.getValue();
        if (selected == null)
            return;
        try {
            CourseProgress progress = service.course(selected.getId());
            var exam = ExamPlannerService.calculate(new StudyboardService().getCurrentProfile(), progress,
                    DailyPlanService.today());
            examHeading.setText(exam.heading());
            examSummary.setText(exam.summary());
            examWorkload.setText(exam.workload(progress));
            var counts = progress.counts();
            int lessonCount = progress.lessons().size();
            courseStatus.setText(progress.complete() ? "Course complete"
                    : progress.publishedLessons() == 0 ? "Course coming soon"
                            : progress.publishedLessons() + " / " + lessonCount + " lessons published");
            lessonValue.setText(progress.completedLessons() + " / " + lessonCount);
            studyValue.setText(counts.studyDone() + " / " + counts.studyTotal());
            practiceValue.setText(counts.practiceDone() + " / " + counts.practiceTotal());
            requiredValue.setText(counts.requiredDone() + " / " + counts.requiredTotal() + " required cards");
            requiredBar.setProgress(
                    counts.requiredTotal() == 0 ? 0 : (double) counts.requiredDone() / counts.requiredTotal());
            var accuracy = service.accuracy(selected.getId());
            accuracyValue.setText(accuracy.firstTotal() == 0 ? "—"
                    : Math.round(accuracy.firstCorrect() * 100.0 / accuracy.firstTotal()) + "%");
            accuracyDetail.setText(accuracy.firstTotal() == 0 ? "No practice answers yet"
                    : accuracy.firstCorrect() + " / " + accuracy.firstTotal() + " first answers correct · "
                            + accuracy.correct() + " / " + accuracy.attempts() + " total attempts correct");
            workloadValue.setText(minutes(progress.remainingMinutes()) + " min remaining");
            workloadDetail.setText(minutes(counts.completedMinutes()) + " / " + minutes(counts.requiredMinutes())
                    + " estimated required card minutes in published lessons. Excludes assessments and review time.");
            for (Category category : progress.categories()) {
                Label value = new Label(category.done() + " / " + category.total());
                Label title = new Label(category.name());
                title.setMinWidth(100);
                ProgressBar bar = new ProgressBar(
                        category.total() == 0 ? 0 : (double) category.done() / category.total());
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.getStyleClass().add("learning-progress");
                HBox.setHgrow(bar, Priority.ALWAYS);
                HBox row = new HBox(12, title, bar, value);
                row.setAlignment(Pos.CENTER_LEFT);
                categoryRows.getChildren().add(row);
            }
            if (progress.categories().isEmpty())
                categoryRows.getChildren().add(label("No published study cards yet.", "muted-text"));
            for (LessonProgress lesson : progress.lessons()) {
                VBox details = new VBox(4, label(lesson.lesson().getTitle(), "learning-heading"),
                        label(lesson.state().label(), "muted-text"));
                HBox.setHgrow(details, Priority.ALWAYS);
                if (lesson.assessment() != null) {
                    var a = lesson.assessment();
                    details.getChildren()
                            .add(label(
                                    lesson.counts().requiredDone() + " / " + lesson.counts().requiredTotal()
                                            + " required cards · "
                                            + (a.best() < 0 ? "No submitted assessment" : "Best " + a.best() + " / 15"),
                                    "muted-text"));
                }
                Button button = new Button("History");
                button.getStyleClass().add("secondary-button");
                button.setDisable(lesson.assessment() == null);
                button.setOnAction(event -> shell.openAssessment(lesson.lesson().getId()));
                HBox row = new HBox(12, details, button);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("section-row");
                lessonRows.getChildren().add(row);
            }
            if (progress.lessons().isEmpty())
                lessonRows.getChildren().add(label("No lesson slots yet.", "muted-text"));
            var events = service.recent(selected.getId());
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMM, HH:mm");
            for (var event : events) {
                VBox details = new VBox(3, label(event.title(), "learning-heading"), label(
                        event.kind() + " · " + event.lesson() + " · " + event.time().format(format), "muted-text"));
                HBox.setHgrow(details, Priority.ALWAYS);
                Label result = label(event.result(), "muted-text");
                HBox row = new HBox(10, details, result);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("section-row");
                activityRows.getChildren().add(row);
            }
            if (events.isEmpty())
                activityRows.getChildren()
                        .add(label("Your saved study and assessment activity will appear here.", "muted-text"));
        } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
            clear();
            showError(e);
        }
    }

    // Format the duration for display.
    private String minutes(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    // Construct a styled label for display.
    private Label label(String value, String style) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    // Handle navigation to the roadmap view.
    @FXML
    private void handleRoadmap() {
        shell.openRoadmap();
    }

    // Reset the displayed values.
    private void clear() {
        for (Label l : new Label[] { examHeading, examSummary, examWorkload, courseStatus, lessonValue, studyValue,
                practiceValue, requiredValue, accuracyValue, accuracyDetail, workloadValue, workloadDetail })
            l.setText("—");
        requiredBar.setProgress(0);
        categoryRows.getChildren().clear();
        lessonRows.getChildren().clear();
        activityRows.getChildren().clear();
        errorLabel.setVisible(false);
    }

    // Display the supplied error message.
    private void showError(Exception e) {
        errorLabel.setText("Unable to load progress. Check the database connection.");
        errorLabel.setVisible(true);
        e.printStackTrace();
    }
}
