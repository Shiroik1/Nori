package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.service.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ExamSettingsController {
    @FXML
    private Label target, summary, workload, preview, message;
    @FXML
    private ComboBox<String> level;
    @FXML
    private DatePicker date;
    @FXML
    private Spinner<Integer> weeks;
    @FXML
    private Button save, remove;

    private final ExamPlannerService planner = new ExamPlannerService();

    // Initialize controls and load the data required for this screen.
    @FXML
    private void initialize() {
        level.getItems().setAll(ExamPlannerService.LEVELS);
        weeks.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 4));
        date.valueProperty().addListener((obs, old, value) -> updatePreview());
        weeks.valueProperty().addListener((obs, old, value) -> updatePreview());
        level.valueProperty().addListener((obs, old, value) -> updatePreview());
        load();
    }

    // Load the required data from its source.
    private boolean load() {
        save.setDisable(true);
        remove.setDisable(true);
        try {
            var profile = new StudyboardService().getCurrentProfile();
            var progress = new StudentProgressService().course(profile.getSelectedCourseId());
            var plan = ExamPlannerService.calculate(profile, progress, DailyPlanService.today());
            target.setText(plan.heading());
            summary.setText(plan.summary());
            workload.setText(plan.workload(progress));
            boolean enabled = Boolean.TRUE.equals(profile.getHasExamTarget());
            level.setValue(enabled ? profile.getExamLevel() : "N5");
            date.setValue(enabled ? profile.getExamDate() : null);
            weeks.getValueFactory().setValue(enabled ? Math.clamp(profile.getRevisionWeeks(), 1, 12) : 4);
            updatePreview();
            save.setDisable(false);
            remove.setDisable(!enabled);
            return true;
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            feedback("Unable to load your exam settings. Reopen Settings to retry.", false);
            return false;
        }
    }

    // Recalculate the exam plan preview from current input.
    private void updatePreview() {
        message.setText("");
        if (date.getValue() == null) {
            preview.setText("Select your scheduled exam date. Four weeks are reserved for revision by default.");
            return;
        }
        var start = date.getValue().minusWeeks(weeks.getValue());
        var today = DailyPlanService.today();
        String hint = "Final revision starts " + start.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
                + ".";
        if (date.getValue().isBefore(today))
            hint = "This date has passed. Choose another date.";
        else if (date.getValue().isEqual(today))
            hint = "The exam is today.";
        else if (!start.isAfter(today))
            hint += " You are already in the revision period.";
        if (level.getValue() != null && !"N5".equals(level.getValue()))
            hint += " Only the countdown is available for this level.";
        preview.setText(hint);
    }

    // Validate and save the current exam settings.
    @FXML
    private void handleSave() {
        try {
            planner.save(level.getValue(), date.getValue(), weeks.getValue());
            if (load())
                feedback("Exam target saved.", true);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            feedback(ex.getMessage(), false);
        } catch (SQLException ex) {
            feedback("Unable to save your exam target. Check your connection.", false);
        }
    }

    // Remove the saved exam target after confirmation.
    @FXML
    private void handleRemove() {
        Alert confirm = NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                "Your saved study progress and today's tasks will stay in place.", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Remove your JLPT exam target?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
            return;
        try {
            planner.remove();
            if (load())
                feedback("Exam target removed.", true);
        } catch (SQLException | IllegalArgumentException | IllegalStateException ex) {
            feedback("Unable to remove the target. Reopen Settings to check your account.", false);
        }
    }

    // Display the result of the last action.
    private void feedback(String text, boolean success) {
        message.getStyleClass().removeAll("learning-correct", "error-label");
        message.getStyleClass().add(success ? "learning-correct" : "error-label");
        message.setText(text);
    }
}
