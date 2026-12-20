package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.Course;
import com.tofudev.nori.model.StudentProfile;
import com.tofudev.nori.service.StudyboardService;
import com.tofudev.nori.service.StudentProgressService;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Button;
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


    @FXML private Label courseProgressLabel;
    @FXML private ProgressBar courseProgressBar;
    @FXML private Label nextLessonLabel;
    @FXML private Button continueButton;
    private StudentProgressService.LessonProgress nextLesson;
    @FXML private void handleContinue() {
        if(nextLesson==null || nextLesson.assessment()==null) {shell.openRoadmap();return;}
        var assessment=nextLesson.assessment();
        if(assessment.openAttempt()!=null || assessment.requiredComplete()) {
            shell.openAssessment(nextLesson.lesson().getId());return;
        }
        for(var section:nextLesson.sections()) {
            if(section.section().isRequired() && section.counts().total()==0) {
                shell.openRoadmap();return;
            }
            if(section.section().isRequired() && section.counts().requiredDone()<section.counts().requiredTotal()) {
                shell.openLearningSession(section.section().getId(),true);return;
            }
        }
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
        try {
            var progress=new StudentProgressService().course(course.getId());
            int size=progress.lessons().size();
            courseProgressBar.setProgress(size==0?0:progress.completedLessons()/(double)size);
            courseProgressLabel.setText(progress.completedLessons()+" / "+size+" lessons completed");
            nextLesson=progress.nextLesson();
            if(progress.complete()) {
                nextLessonLabel.setText("Course complete. Revisit your studied material.");
                continueButton.setText("Open Roadmap");
            } else if(nextLesson==null || nextLesson.assessment()==null ||
                    nextLesson.state()==StudentProgressService.LessonState.COMING_SOON) {
                nextLessonLabel.setText("Next lesson is coming soon. Review available material on Roadmap.");
                continueButton.setText("Open Roadmap");
            } else {
                nextLessonLabel.setText(nextLesson.lesson().getTitle()+" · "+nextLesson.state().label());
                continueButton.setText(nextLesson.state()==StudentProgressService.LessonState.ASSESSMENT_PENDING?"View lesson":"Continue");
            }
        } catch(SQLException | IllegalArgumentException | IllegalStateException e) {
            errorLabel.setText("Course progress could not be loaded.");
            continueButton.setText("Open Roadmap");
            e.printStackTrace();
        }
    }
}
