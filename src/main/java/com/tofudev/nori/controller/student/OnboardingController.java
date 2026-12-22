package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.*;
import com.tofudev.nori.service.CourseRecommendationService;
import com.tofudev.nori.service.OnboardingService;
import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.util.SessionManager;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public class OnboardingController {

    private int currentStep = 1;
    private static final int TOTAL_STEPS = 7;
    private List<VBox> cards;
    private static final ZoneId NORI_ZONE = ZoneId.of("Asia/Yangon");

    private StudentProfile profile;
    private final OnboardingService onboardingService = new OnboardingService();
    private final CourseRecommendationService recommendationService = new CourseRecommendationService();

    private boolean hasUnsavedChanges = false;
    private Window onboardingWindow;
    private final EventHandler<WindowEvent> closeHandler = this::handleCloseRequest;

    private Course recommendedCourse;

    @FXML
    private Button backButton;

    @FXML
    private RadioButton bothKanaRadio;

    @FXML
    private StackPane cardDeck;

    @FXML
    private RadioButton communicationRadio;

    @FXML
    private Button continueButton;

    @FXML
    private ComboBox<Course> courseSelectionBox;

    @FXML
    private Spinner<Integer> dailyGoalSpinner;

    @FXML
    private Label errorLabel;

    @FXML
    private DatePicker examDatePicker;

    @FXML
    private VBox examDetailCard;

    @FXML
    private ComboBox<String> examLevelBox;

    @FXML
    private RadioButton examNoRadio;

    @FXML
    private VBox examTargetCard;

    @FXML
    private ToggleGroup examTargetGroup;

    @FXML
    private RadioButton examYesRadio;

    @FXML
    private VBox experienceCard;

    @FXML
    private ToggleGroup experienceGroup;

    @FXML
    private RadioButton hiraganaRadio;

    @FXML
    private RadioButton jlptRadio;

    @FXML
    private VBox kanaCard;

    @FXML
    private ToggleGroup kanaGroup;

    @FXML
    private RadioButton kanaNoneRadio;

    @FXML
    private RadioButton katakanaRadio;

    @FXML
    private VBox learningGoalCard;

    @FXML
    private ToggleGroup learningGoalGroup;

    @FXML
    private RadioButton min120Radio;

    @FXML
    private RadioButton min15Radio;

    @FXML
    private RadioButton min30Radio;

    @FXML
    private RadioButton min45Radio;

    @FXML
    private RadioButton min60Radio;

    @FXML
    private RadioButton min90Radio;

    @FXML
    private RadioButton neverStudiedRadio;

    @FXML
    private ProgressBar onboardingProgress;

    @FXML
    private RadioButton personalInterestRadio;

    @FXML
    private StackPane questionCards;

    @FXML
    private VBox recommendationCard;

    @FXML
    private Label recommendationGoalLabel;

    @FXML
    private Label recommendationReasonLabel;

    @FXML
    private Label recommendedCourseLabel;

    @FXML
    private Spinner<Integer> revisionWeeksSpinner;

    @FXML
    private Label stepLabel;

    @FXML
    private RadioButton studiedHigherRadio;

    @FXML
    private RadioButton studiedLittleRadio;

    @FXML
    private RadioButton studiedN5Radio;

    @FXML
    private VBox studyHabitCard;

    @FXML
    private ToggleGroup studyHabitGroup;

    @FXML
    private RadioButton studyRadio;

    @FXML
    private RadioButton workRadio;

    // Restore the student's saved onboarding state and configure the questionnaire controls.
    @FXML
    private void initialize() throws SQLException {
        neverStudiedRadio.setUserData(JapaneseExperience.NEVER);
        studiedLittleRadio.setUserData(JapaneseExperience.BASICS);
        studiedN5Radio.setUserData(JapaneseExperience.N5);
        studiedHigherRadio.setUserData(JapaneseExperience.N4_OR_HIGHER);

        kanaNoneRadio.setUserData(KanaKnowledge.NEITHER);
        hiraganaRadio.setUserData(KanaKnowledge.HIRA);
        katakanaRadio.setUserData(KanaKnowledge.KATA);
        bothKanaRadio.setUserData(KanaKnowledge.BOTH);

        personalInterestRadio.setUserData(LearningGoal.PERSONAL_INTEREST);
        jlptRadio.setUserData(LearningGoal.JLPT);
        studyRadio.setUserData(LearningGoal.STUDY);
        workRadio.setUserData(LearningGoal.WORK);
        communicationRadio.setUserData(LearningGoal.EVERYDAY);

        min15Radio.setUserData(15);
        min30Radio.setUserData(30);
        min45Radio.setUserData(45);
        min60Radio.setUserData(60);
        min90Radio.setUserData(90);
        min120Radio.setUserData(120);

        examYesRadio.setUserData(true);
        examNoRadio.setUserData(false);

        examLevelBox.getItems().setAll("N5", "N4", "N3", "N2", "N1");

        cards = List.of(experienceCard, kanaCard, learningGoalCard, studyHabitCard, examTargetCard, examDetailCard,
                recommendationCard);

        dailyGoalSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 240, 30, 5));
        revisionWeeksSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 4, 1));

        if (!SessionManager.hasRole(UserRole.STUDENT)) {
            throw new IllegalStateException("Student authentication is required.");
        }
        long studentId = SessionManager.getCurrentUser().getId();

        try {
            profile = onboardingService.getOrCreateProfile(studentId);
            restoreAnswers();

            int savedStep = profile.getOnboardingStep();

            if (savedStep < 1 || savedStep > TOTAL_STEPS) {
                savedStep = 1;
            }

            if (savedStep == TOTAL_STEPS) {
                restoreRecommendations();
            }

            showStep(savedStep);

            setupChangeListeners();
            setupCloseHandler();
            hasUnsavedChanges = false;
        } catch (SQLException e) {
            errorLabel.setText("Unable to load your student profile.");
            continueButton.setDisable(true);
            backButton.setDisable(true);
            e.printStackTrace();

        } catch (IllegalStateException e) {
            errorLabel.setText(e.getMessage());
            continueButton.setDisable(true);
            backButton.setDisable(true);
        }

    }

    // Return to the previous questionnaire step.
    @FXML
    void handleBack(ActionEvent event) {
        if (currentStep <= 1 || profile == null) {
            return;
        }

        int previousStep = currentStep - 1;

        if (currentStep == 3 && profile.getExperience() == JapaneseExperience.NEVER) {
            previousStep = 1;
        }

        if (currentStep == 7 && examNoRadio.isSelected()) {
            previousStep = 5;
        }

        collectCurrentAnswers();
        saveAndShow(previousStep);
    }

    // Validate and save the current step before progressing.
    @FXML
    void handleContinue(ActionEvent event) {
        if (profile == null) {
            return;
        }

        if (profile.isOnboardingCompleted()) {
            openStudentShell();
            return;
        }

        try {
            validateCurrentStep();

            if (currentStep == TOTAL_STEPS && !confirmCourseOverride()) {
                return;
            }

            collectCurrentAnswers();

            if (currentStep == TOTAL_STEPS) {
                finishOnboarding();
                return;
            }

            int nextStep = determineNextStep();
            if (nextStep == TOTAL_STEPS) {
                prepareRecommendation();
            }
            saveAndShow(nextStep);
        } catch (IllegalArgumentException | SQLException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    // Display the questionnaire card for the current step.
    private void showStep(int step) {
        if (step < 1 || step > TOTAL_STEPS) {
            throw new IllegalArgumentException("Invalid questionnaire step.");
        }

        for (VBox card : cards) {
            card.setVisible(false);
            card.setManaged(false);
        }

        VBox selectedCard = cards.get(step - 1);

        selectedCard.setVisible(true);
        selectedCard.setManaged(true);
        currentStep = step;

        onboardingProgress.setProgress((double) currentStep / TOTAL_STEPS);

        stepLabel.setText("Step " + currentStep + " of " + TOTAL_STEPS);

        backButton.setDisable(currentStep == 1);

        continueButton.setText(currentStep == TOTAL_STEPS ? "Start Learning" : "Continue");

        errorLabel.setText("");
    }

    // Check required answers before allowing the student to continue.
    private void validateCurrentStep() {
        switch (currentStep) {
        case 1 -> {
            if (experienceGroup.getSelectedToggle() == null) {
                throw new IllegalArgumentException("Please select your Japanese experience.");
            }
        }
        case 2 -> {
            if (kanaGroup.getSelectedToggle() == null) {
                throw new IllegalArgumentException("Please select your kana knowledge.");
            }
        }
        case 3 -> {
            if (learningGoalGroup.getSelectedToggle() == null) {
                throw new IllegalArgumentException("Please select your reason for learning Japanese.");
            }
        }
        case 4 -> {
            if (studyHabitGroup.getSelectedToggle() == null) {
                throw new IllegalArgumentException("Please select your free time for studying.");
            }
        }
        case 5 -> {
            if (examTargetGroup.getSelectedToggle() == null) {
                throw new IllegalArgumentException("Please select an option.");
            }
        }
        case 6 -> {
            String examLevel = examLevelBox.getValue();
            LocalDate examDate = examDatePicker.getValue();
            Integer revisionWeeks = revisionWeeksSpinner.getValue();

            if (examLevel == null) {
                throw new IllegalArgumentException("Please select your target level.");
            }
            if (examDate == null) {
                throw new IllegalArgumentException("Please select your exam date.");
            }
            if (examDate.isBefore(LocalDate.now(NORI_ZONE))) {
                throw new IllegalArgumentException("Exam date must be in the future.");
            }
            if (revisionWeeks == null || revisionWeeks < 1 || revisionWeeks > 12) {
                throw new IllegalArgumentException("Revision period must be between 1 and 12 weeks.");
            }
        }
        case 7 -> {
            Course selectedCourse = courseSelectionBox.getValue();
            Integer dailyGoal = dailyGoalSpinner.getValue();

            if (selectedCourse == null) {
                throw new IllegalArgumentException("Please select your starting course.");
            }
            if (dailyGoal == null || dailyGoal < 10 || dailyGoal > 240) {
                throw new IllegalArgumentException("Daily study goal must be between 10 and 240 minutes.");
            }
        }

        }
    }

    // Copy questionnaire selections into the student profile.
    private void collectCurrentAnswers() {
        switch (currentStep) {
        case 1 -> {
            JapaneseExperience experience = (JapaneseExperience) getSelectedValue(experienceGroup);
            profile.setExperience(experience);
            if (experience == JapaneseExperience.NEVER) {
                profile.setKanaKnowledge(KanaKnowledge.NEITHER);
                kanaNoneRadio.setSelected(true);
            }
        }
        case 2 -> {
            KanaKnowledge kanaKnowledge = (KanaKnowledge) getSelectedValue(kanaGroup);
            profile.setKanaKnowledge(kanaKnowledge);
        }
        case 3 -> {
            LearningGoal learningGoal = (LearningGoal) getSelectedValue(learningGoalGroup);
            profile.setLearningGoal(learningGoal);
        }
        case 4 -> {
            Integer availableMinutes = (Integer) getSelectedValue(studyHabitGroup);
            profile.setAvailableMinutes(availableMinutes);
        }
        case 5 -> {
            if (examTargetGroup.getSelectedToggle() != null) {
                Boolean hasExamTarget = (Boolean) examTargetGroup.getSelectedToggle().getUserData();

                profile.setHasExamTarget(hasExamTarget);

                if (!hasExamTarget) {
                    profile.setExamLevel(null);
                    profile.setExamDate(null);
                    profile.setRevisionWeeks(4);
                }
            }
        }
        case 6 -> {
            profile.setExamLevel(examLevelBox.getValue());
            profile.setExamDate(examDatePicker.getValue());
            profile.setRevisionWeeks(revisionWeeksSpinner.getValue());
        }
        case 7 -> {
            Course selectedCourse = courseSelectionBox.getValue();
            if (selectedCourse != null) {
                profile.setSelectedCourseId(selectedCourse.getId());
            }
            profile.setDailyGoalMinutes(dailyGoalSpinner.getValue());
        }
        }
    }

    // Save draft answers and show the requested onboarding step.
    private void saveAndShow(int targetStep) {
        int previousSavedStep = profile.getOnboardingStep();

        try {
            profile.setOnboardingStep(targetStep);
            if (!onboardingService.saveDraft(profile)) {
                profile.setOnboardingStep(previousSavedStep);
                errorLabel.setText("Unable to save your progress.");
                return;
            }
        } catch (SQLException e) {
            profile.setOnboardingStep(previousSavedStep);
            errorLabel.setText("Unable to save your progress. Please try again.");
            e.printStackTrace();
            return;
        } catch (IllegalArgumentException | IllegalStateException e) {
            profile.setOnboardingStep(previousSavedStep);
            errorLabel.setText(e.getMessage());
            return;
        }
        showStep(targetStep);
        hasUnsavedChanges = false;
    }

    // Determine which questionnaire step follows the current answers.
    private int determineNextStep() {
        if (currentStep == 1 && profile.getExperience() == JapaneseExperience.NEVER) {
            return 3;
        }
        if (currentStep == 5 && examNoRadio.isSelected()) {
            return 7;
        }
        return currentStep + 1;
    }

    // Load only the courses currently available for enrollment.
    private void loadSelectableCourses() throws SQLException {
        List<Course> courses = onboardingService.getSelectableCourses();
        courseSelectionBox.getItems().setAll(courses);
    }

    // Calculate the recommended course and study goal from questionnaire answers.
    private void prepareRecommendation() throws SQLException {
        recommendedCourse = recommendationService.recommendCourse(profile);
        if (recommendedCourse == null) {
            throw new IllegalStateException("Unable to generate a course recommendation.");
        }

        profile.setRecommendedCourseId(recommendedCourse.getId());

        recommendedCourseLabel.setText(recommendedCourse.getTitle());
        recommendationReasonLabel.setText(recommendationService.getRecommendationReason(profile));

        int recommendedGoal = profile.getAvailableMinutes();
        recommendationGoalLabel.setText(recommendedGoal + " minutes per day");

        loadSelectableCourses();

        Course selectedCourse = findSelectableCourse(profile.getSelectedCourseId());

        if (selectedCourse == null) {
            selectedCourse = findSelectableCourse(recommendedCourse.getId());
        }

        if (selectedCourse == null) {
            throw new IllegalStateException("Recommended course is not selectable");
        }

        courseSelectionBox.setValue(selectedCourse);
        Integer dailyGoal = profile.getDailyGoalMinutes();

        if (dailyGoal == null) {
            dailyGoal = recommendedGoal;
        }

        dailyGoalSpinner.getValueFactory().setValue(dailyGoal);
        profile.setSelectedCourseId(selectedCourse.getId());
        profile.setDailyGoalMinutes(dailyGoal);
    }

    // Ask the student to confirm a different course from the recommendation.
    private boolean confirmCourseOverride() {
        Course selectedCourse = courseSelectionBox.getValue();

        if (recommendedCourse == null || selectedCourse == null) {
            throw new IllegalStateException("Course information is unavailable.");
        }

        boolean needsWarning = "FUNDAMENTALS".equals(recommendedCourse.getCode())
                && "N5".equals(selectedCourse.getCode());

        if (!needsWarning) {
            return true;
        }

        ButtonType proceedButton = new ButtonType("Start N5", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Choose Another Course", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alert = NavigationUtil.alert(Alert.AlertType.WARNING);

        alert.setTitle("Course Selection");
        alert.setHeaderText("Are you ready to start N5?");
        alert.setContentText("N5 assumes you can read hiragana and katakana. "
                + "Starting here without sufficient knowledge " + "may make learning more difficult.");

        alert.getButtonTypes().setAll(proceedButton, cancelButton);

        return alert.showAndWait().orElse(cancelButton) == proceedButton;
    }

    // Restore a saved questionnaire choice to its toggle group.
    private void restoreToggle(ToggleGroup group, Object value) {
        group.selectToggle(null);

        if (value == null) {
            return;
        }

        for (Toggle toggle : group.getToggles()) {
            if (value.equals(toggle.getUserData())) {
                group.selectToggle(toggle);
                return;
            }
        }
    }

    // Populate questionnaire controls from the saved student profile.
    private void restoreAnswers() {
        restoreToggle(experienceGroup, profile.getExperience());
        restoreToggle(kanaGroup, profile.getKanaKnowledge());
        restoreToggle(learningGoalGroup, profile.getLearningGoal());
        restoreToggle(studyHabitGroup, profile.getAvailableMinutes());
        restoreToggle(examTargetGroup, profile.getHasExamTarget());
        examLevelBox.setValue(profile.getExamLevel());
        examDatePicker.setValue(profile.getExamDate());
        revisionWeeksSpinner.getValueFactory().setValue(profile.getRevisionWeeks());
    }

    // Find an available course matching the stored identifier.
    private Course findSelectableCourse(Long courseId) {
        if (courseId == null) {
            return null;
        }

        for (Course course : courseSelectionBox.getItems()) {
            if (course.getId() == courseId.longValue()) {
                return course;
            }
        }

        return null;
    }

    // Restore the selected and recommended course values.
    private void restoreRecommendations() throws SQLException {
        loadSelectableCourses();

        recommendedCourse = findSelectableCourse(profile.getRecommendedCourseId());

        if (recommendedCourse == null) {
            throw new IllegalStateException("Saved recommended course is unavailable.");
        }

        recommendedCourseLabel.setText(recommendedCourse.getTitle());
        recommendationReasonLabel.setText(recommendationService.getRecommendationReason(profile));
        int recommendedGoal = profile.getAvailableMinutes();

        recommendationGoalLabel.setText(recommendedGoal + " minute per day");

        Course selectedCourse = findSelectableCourse(profile.getSelectedCourseId());

        if (selectedCourse == null) {
            selectedCourse = recommendedCourse;
        }

        courseSelectionBox.setValue(selectedCourse);
        Integer dailyGoal = profile.getDailyGoalMinutes();
        if (dailyGoal == null) {
            dailyGoal = recommendedGoal;
        }
        dailyGoalSpinner.getValueFactory().setValue(dailyGoal);
    }

    // Read the value represented by the selected toggle.
    private Object getSelectedValue(ToggleGroup group) {
        Toggle selected = group.getSelectedToggle();
        return selected == null ? null : selected.getUserData();
    }

    // React to questionnaire input changes and update dependent controls.
    private void setupChangeListeners() {
        InvalidationListener listener = observable -> hasUnsavedChanges = true;

        experienceGroup.selectedToggleProperty().addListener(listener);
        kanaGroup.selectedToggleProperty().addListener(listener);
        learningGoalGroup.selectedToggleProperty().addListener(listener);
        studyHabitGroup.selectedToggleProperty().addListener(listener);
        examTargetGroup.selectedToggleProperty().addListener(listener);

        examLevelBox.valueProperty().addListener(listener);
        examDatePicker.valueProperty().addListener(listener);
        revisionWeeksSpinner.valueProperty().addListener(listener);

        courseSelectionBox.valueProperty().addListener(listener);
        dailyGoalSpinner.valueProperty().addListener(listener);
    }

    // Preserve onboarding progress when the window is closed.
    private void handleCloseRequest(WindowEvent event) {
        if (!hasUnsavedChanges) {
            return;
        }

        ButtonType discardButton = new ButtonType("Discard Changes", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType("Keep Studying", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert alert = NavigationUtil.alert(Alert.AlertType.CONFIRMATION);

        alert.initOwner(onboardingWindow);
        alert.setTitle("Unsaved Changes");
        alert.setHeaderText("Your latest answers have not been saved.");
        alert.setContentText(
                "Your previously saved onboarding progress will be retained." + "Are your sure you want to exit?");

        alert.getButtonTypes().setAll(discardButton, cancelButton);

        ButtonType result = alert.showAndWait().orElse(cancelButton);

        if (result != discardButton) {
            event.consume();
        }
    }

    // Register a window close handler for incomplete onboarding.
    private void setupCloseHandler() {
        Platform.runLater(() -> {
            onboardingWindow = continueButton.getScene().getWindow();
            onboardingWindow.addEventHandler(WindowEvent.WINDOW_CLOSE_REQUEST, closeHandler);
        });
    }

    // Remove the onboarding-specific close handler before entering the main app.
    private void removeCloseHandler() {
        if (onboardingWindow != null) {
            onboardingWindow.removeEventHandler(WindowEvent.WINDOW_CLOSE_REQUEST, closeHandler);
        }
    }

    // Validate the final profile, complete onboarding and enter the student area.
    private void finishOnboarding() throws SQLException {
        boolean success = onboardingService.completeOnboarding(profile);

        if (!success) {
            errorLabel.setText("Unable to complete onboarding. Please try again.");
            return;
        }

        hasUnsavedChanges = false;
        openStudentShell();
    }

    // Navigate to the student workspace after onboarding.
    private void openStudentShell() {
        try {
            NavigationUtil.navigate("/fxml/student/student-shell.fxml");
            removeCloseHandler();
        } catch (IOException e) {
            errorLabel.setText("Onboarding is complete, but the Studyboard could not be opened.");
            continueButton.setText("Open Studyboard");
            e.printStackTrace();
        }
    }

}
