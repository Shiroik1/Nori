package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.*;
import com.tofudev.nori.service.OnboardingService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class OnboardingController {

    private int currentStep = 1;
    private static final int TOTAL_STEPS = 7;
    private List<VBox> cards;

    private StudentProfile profile;
    private final OnboardingService onboardingService = new OnboardingService();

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
    private ComboBox<?> courseSelectionBox;

    @FXML
    private Label courseWarningLabel;

    @FXML
    private Spinner<?> dailyGoalSpinner;

    @FXML
    private Label errorLabel;

    @FXML
    private DatePicker examDatePicker;

    @FXML
    private VBox examDetailCard;

    @FXML
    private ComboBox<?> examLevelBox;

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
    private Spinner<?> revisionWeeksSpinner;

    @FXML
    private Hyperlink skipLink;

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

    @FXML
    private void initialize(){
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

        cards = List.of(
                experienceCard,
                kanaCard,
                learningGoalCard,
                studyHabitCard,
                examTargetCard,
                examDetailCard,
                recommendationCard
        );
        showStep(1);
    }

    @FXML
    void handleBack(ActionEvent event) {
        if(currentStep <= 1){
            return;
        }

        int previousStep = currentStep - 1;

        if(currentStep == 3 && profile.getExperience() == JapaneseExperience.NEVER){
            previousStep = 1;
        }
        if(currentStep == 7 && examNoRadio.isSelected()){
            previousStep = 5;
        }

        showStep(previousStep);
    }

    @FXML
    void handleContinue(ActionEvent event) {
        int previousSavedStep = profile.getOnboardingStep();
        try{
            validateCurrentStep();
            collectCurrentAnswers();
            if(currentStep == TOTAL_STEPS){
                return;
            }

            int nextStep = determineNextStep();
            profile.setOnboardingStep(nextStep);

            boolean success = onboardingService.saveProfile(profile);
            if(success){
                showStep(nextStep);
            }
            else{
                profile.setOnboardingStep(previousSavedStep);
                errorLabel.setText("Unable to save your progress.");
            }
        }
        catch (IllegalArgumentException e){
            profile.setOnboardingStep(previousSavedStep);
            errorLabel.setText(e.getMessage());
        }
        catch (SQLException e){
            profile.setOnboardingStep(previousSavedStep);
            errorLabel.setText("Unable to save your progress. Please try again.");
            e.printStackTrace();
        }
    }

    private void showStep(int step){
        if(step < 1 || step > TOTAL_STEPS){
            throw new IllegalArgumentException("Invalid questionnaire step.");
        }

        for(VBox card: cards){
            card.setVisible(false);
            card.setManaged(false);
        }

        VBox selectedCard = cards.get(step - 1);

        selectedCard.setVisible(true);
        selectedCard.setManaged(true);
        currentStep = step;

        onboardingProgress.setProgress((double) currentStep/TOTAL_STEPS);

        stepLabel.setText("Step " + currentStep + " of " + TOTAL_STEPS);

        backButton.setDisable(currentStep == 1);

        continueButton.setText(
                currentStep == TOTAL_STEPS ? "Start Learning" : "Continue"
        );

        errorLabel.setText("");
    }

    private void validateCurrentStep(){
        switch (currentStep){
            case 1 -> {
                if(experienceGroup.getSelectedToggle() == null){
                    throw new IllegalArgumentException("Please select your Japanese experience.");
                }
            }
             case 2 -> {
                if(kanaGroup.getSelectedToggle() == null){
                    throw new IllegalArgumentException("Please select your kana knowledge.");
                }
             }
             case 3 -> {
                if(learningGoalGroup.getSelectedToggle() == null){
                    throw new IllegalArgumentException("Please select your reason for learning Japanese.");
                }
             }
             case 4 -> {
                if(studyHabitGroup.getSelectedToggle() == null){
                    throw new IllegalArgumentException("Please select your free time for studying.");
                }
             }
             case 5 -> {
                if(examTargetGroup.getSelectedToggle() == null){
                    throw new IllegalArgumentException("Please select an option.");
                }
             }
             case 6 -> {
                String examLevel = (String) examLevelBox.getValue();
                LocalDate examDate = examDatePicker.getValue();
                Integer revisionWeeks = (Integer) revisionWeeksSpinner.getValue();

                if(examLevel == null){
                    throw new IllegalArgumentException("Please select your target level.");
                }
                if(examDate == null){
                    throw new IllegalArgumentException("Please select your exam date.");
                }
                if(!examDate.isAfter(LocalDate.now())){
                    throw new IllegalArgumentException("Exam date must be in the future.");
                }
                if(revisionWeeks == null || revisionWeeks < 1 || revisionWeeks > 12){
                    throw new IllegalArgumentException("Revision period must be between 1 and 12 weeks.");
                }
             }
             case 7 -> {
                 Course selectedCourse = (Course) courseSelectionBox.getValue();
                 Integer dailyGoal = (Integer) dailyGoalSpinner.getValue();

                 if(selectedCourse == null){
                     throw new IllegalArgumentException("Please select your starting course.");
                 }
                 if(dailyGoal == null || dailyGoal <= 0){
                     throw new IllegalArgumentException("Please select a valid study goal.");
                 }
             }

        }
    }

    private void collectCurrentAnswers(){
        switch (currentStep){
            case 1 -> {
                JapaneseExperience experience = (JapaneseExperience) experienceGroup.getSelectedToggle().getUserData();
                profile.setExperience(experience);
            }
            case 2 -> {
                KanaKnowledge kanaKnowledge = (KanaKnowledge) kanaGroup.getSelectedToggle().getUserData();
                profile.setKanaKnowledge(kanaKnowledge);
            }
            case 3 -> {
                LearningGoal learningGoal = (LearningGoal) learningGoalGroup.getSelectedToggle().getUserData();
                profile.setLearningGoal(learningGoal);
            }
            case 4 -> {
                Integer availableMinutes = (Integer) studyHabitGroup.getSelectedToggle().getUserData();
                profile.setAvailableMinutes(availableMinutes);
            }
            case 5 -> {
                if(examNoRadio.isSelected()){
                    profile.setExamLevel(null);
                    profile.setExamDate(null);
                    profile.setRevisionWeeks(4);
                }
            }
            case 6 -> {
                profile.setExamLevel((String) examLevelBox.getValue());
                profile.setExamDate(examDatePicker.getValue());
                profile.setRevisionWeeks((Integer) revisionWeeksSpinner.getValue());
            }
            case 7 -> {
                Course selectedCourse = (Course) courseSelectionBox.getValue();
                profile.setSelectedCourseId(selectedCourse.getId());
                profile.setDailyGoalMinutes((Integer) dailyGoalSpinner.getValue());
            }
        }
    }

    private int determineNextStep(){
        if(currentStep == 1 && profile.getExperience() == JapaneseExperience.NEVER){
            return 3;
        }
        if(currentStep == 5 && examNoRadio.isSelected()){
            return 7;
        }
        return currentStep;
    }


}
