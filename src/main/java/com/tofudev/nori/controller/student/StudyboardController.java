package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.Course;
import com.tofudev.nori.model.StudentProfile;
import com.tofudev.nori.service.StudyboardService;
import com.tofudev.nori.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.sql.SQLException;

public class StudyboardController {
    private StudentShellController shell;

    public void setShell(StudentShellController shell) {
        this.shell = shell;
    }

    @FXML
    private void handleOpenRoadmap() {
        shell.openRoadmap();
    }


    @FXML
    private Label courseNameLabel;

    @FXML
    private Label courseSubtitleLabel;

    @FXML
    private Label dailyGoalLabel;

    @FXML
    private Label errorLabel;

    @FXML
    private Label examTargetLabel;

    @FXML
    private Label greetingLabel;

    @FXML
    private void initialize() throws SQLException {
        errorLabel.setText("");
        loadLearningProfile();
    }

    private final StudyboardService studyboardService = new StudyboardService();

    private void loadLearningProfile() throws SQLException {
        StudentProfile profile = studyboardService.getCurrentProfile();

        Course course = studyboardService.getSelectedCourse(profile);

        greetingLabel.setText("Welcome back, " + SessionManager.getCurrentUser().getDisplayName() + "!");

        courseNameLabel.setText(course.getTitle());

        dailyGoalLabel.setText(profile.getDailyGoalMinutes() + " min");

        if(Boolean.TRUE.equals(profile.getHasExamTarget())){
            examTargetLabel.setText("JLPT " + profile.getExamLevel());
        }
        else{
            examTargetLabel.setText("Not set");
        }

        boolean fundamentals = "FUNDAMENTALS".equals(course.getCode());
        courseSubtitleLabel.setText("Hiragana, Katakana and special sounds");
        courseSubtitleLabel.setVisible(fundamentals);
        courseSubtitleLabel.setManaged(fundamentals);
    }
}
