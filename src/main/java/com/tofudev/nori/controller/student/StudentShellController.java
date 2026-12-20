package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.model.PracticeMode;
import com.tofudev.nori.service.OnboardingService;
import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;

public class StudentShellController {

    private final OnboardingService onboardingService = new OnboardingService();
    private LearningSessionController learningController;
    private AssessmentController assessmentController;

    @FXML
    private StackPane contentArea;

    @FXML
    private Button flashcardsButton;

    @FXML
    private Button libraryButton;

    @FXML
    private Button logoutButton;

    @FXML
    private Label pageTitleLabel;

    @FXML
    private Button practiceButton;

    @FXML
    private Button progressButton;

    @FXML
    private Button roadmapButton;

    @FXML
    private Button settingsButton;

    @FXML
    private Button studyboardButton;

    @FXML
    private Label usernameLabel;

    @FXML
    private Button activeButton;

    @FXML
    void handleFlashcards(ActionEvent event) throws IOException {
        openFlashcards(null,java.util.List.of());
    }

    public void openFlashcards(Long source, java.util.List<Long> assigned) {
        try {
            FXMLLoader loader=new FXMLLoader(getClass().getResource("/fxml/student/flashcards.fxml"));
            Parent page=loader.load();
            FlashcardController controller=loader.getController();
            controller.start(this,source,assigned);
            stopLearningAudio();
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText("Flashcards");
            setActiveButton(assigned.isEmpty()?flashcardsButton:studyboardButton);
        } catch(IOException | SQLException | IllegalArgumentException | IllegalStateException e) {
            showPageError("Unable to open flashcards. Check database scripts 13 and 14. "+e.getMessage(),e);
        }
    }

    @FXML
    void handleLibrary(ActionEvent event) throws IOException {
        openLibrary();
    }

    @FXML
    void handleLogout(ActionEvent event) throws IOException {
        Alert alert = NavigationUtil.alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Logout");
        alert.setHeaderText("Sure you wanna log out?");
        alert.setContentText("You will be back to the login page.");

        if(alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK){
            return;
        }

        stopLearningAudio();
        SessionManager.endSession();
        NavigationUtil.navigate("/fxml/auth/login.fxml");
    }

    @FXML
    void handlePractice(ActionEvent event) throws IOException {
        openPractice();
    }

    @FXML
    void handleProgress(ActionEvent event) throws IOException {
        loadPage("/fxml/student/progress.fxml", "Progress");
        setActiveButton(progressButton);
    }

    @FXML
    void handleRoadmap(ActionEvent event) throws IOException {
        openRoadmap();
    }

    @FXML
    void handleSettings(ActionEvent event) throws IOException {
        loadPage("/fxml/student/settings.fxml", "Settings");
        setActiveButton(settingsButton);
    }

    @FXML
    void handleStudyboard(ActionEvent event) throws IOException {
        loadPage("/fxml/student/studyboard.fxml", "Studyboard");
        setActiveButton(studyboardButton);
    }

    public void openExamSettings() {
        try {handleSettings(null);} catch(IOException e) {showPageError("Unable to open exam settings.",e);}
    }

    public void openProgress() {
        try {handleProgress(null);} catch(IOException e) {showPageError("Unable to open progress.",e);}
    }

    public void openStudyboard() {
        try {handleStudyboard(null);} catch(IOException e) {showPageError("Unable to open Studyboard.",e);}
    }

    public void openDailySession() {
        try {
            var entries=new com.tofudev.nori.service.DailyPlanService().currentGroup();
            if(entries.isEmpty()) {openStudyboard();return;}
            if(entries.getFirst().task().type().equals("FLASHCARD")) {
                openFlashcards(null,entries.stream().map(e->e.task().cardId()).toList());
                return;
            }
            if(entries.getFirst().task().type().equals("ASSESSMENT")) {
                openAssessment(entries.getFirst().task().lessonId(),true);return;
            }
            FXMLLoader loader=new FXMLLoader(getClass().getResource("/fxml/student/learning-session.fxml"));
            Parent page=loader.load();
            LearningSessionController controller=loader.getController();
            controller.startDaily(this,entries);
            stopLearningAudio();learningController=controller;
            contentArea.getChildren().setAll(page);pageTitleLabel.setText("Daily study");setActiveButton(studyboardButton);
        } catch(IOException | SQLException | IllegalStateException | IllegalArgumentException e) {
            showPageError("Unable to open daily task: "+e.getMessage(),e);
        }
    }

    public void openLibrary() {
        try {
            loadPage("/fxml/student/library.fxml","Library");
            setActiveButton(libraryButton);
        } catch(IOException e) {
            showPageError("Unable to open library.",e);
        }
    }

    public void openLibraryCard(long cardId) {
        try {
            FXMLLoader loader=new FXMLLoader(getClass().getResource("/fxml/student/learning-session.fxml"));
            Parent page=loader.load();
            LearningSessionController controller=loader.getController();
            controller.startLibrary(this,cardId);
            stopLearningAudio();
            learningController=controller;
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText("Library");
            setActiveButton(libraryButton);
        } catch(IOException | SQLException | IllegalArgumentException | IllegalStateException e) {
            showPageError("Unable to open study card: "+e.getMessage(),e);
        }
    }

    public void openPractice() {
        try {
            loadPage("/fxml/student/practice.fxml", "Practice");
            setActiveButton(practiceButton);
        } catch (IOException e) {
            showPageError("Unable to open practice.",e);
        }
    }

    public void openPracticeSession(PracticeMode mode) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student/learning-session.fxml"));
            Parent page = loader.load();
            LearningSessionController controller = loader.getController();
            controller.startPractice(this,mode);
            stopLearningAudio();
            learningController=controller;
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText("Practice");
            setActiveButton(practiceButton);
        } catch (IOException | SQLException | IllegalStateException | IllegalArgumentException e) {
            showPageError("Unable to start practice: "+e.getMessage(),e);
        }
    }

    public void openRoadmap() {
        try {
            loadPage("/fxml/student/roadmap.fxml", "Roadmap");
            setActiveButton(roadmapButton);
        } catch (IOException e) {
            showPageError("Unable to open the roadmap.", e);
        }
    }

    public void openLearningSession(long sectionId, boolean resume) {
        openSession(sectionId, resume);
    }

    public void openAssessment(long lessonId) {openAssessment(lessonId,false);}

    private void openAssessment(long lessonId,boolean daily) {
        try {
            FXMLLoader loader=new FXMLLoader(getClass().getResource("/fxml/student/assessment.fxml"));
            Parent page=loader.load();
            AssessmentController controller=loader.getController();
            controller.start(this,lessonId);
            controller.setDailyMode(daily);
            stopLearningAudio();
            assessmentController=controller;
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText("Lesson Assessment");
            setActiveButton(daily?studyboardButton:roadmapButton);
        } catch(IOException | SQLException | IllegalStateException | IllegalArgumentException e) {
            showPageError("Unable to open assessment: "+e.getMessage(),e);
        }
    }

    private void openSession(long id, boolean resume) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student/learning-session.fxml"));
            Parent page = loader.load();
            LearningSessionController controller = loader.getController();
            controller.start(this,id,resume);
            stopLearningAudio();
            learningController = controller;
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText("Learning Session");
            setActiveButton(roadmapButton);
        } catch (IOException | SQLException | IllegalStateException | IllegalArgumentException e) {
            showPageError("Unable to start learning: " + e.getMessage(), e);
        }
    }

    private void stopLearningAudio() {
        if(assessmentController!=null) {
            assessmentController.stopAudio();
            assessmentController=null;
        }
        if (learningController != null) {
            learningController.stopAudio();
            learningController = null;
        }
    }

    private void showPageError(String message, Exception e) {
        e.printStackTrace();
        Alert alert = NavigationUtil.alert(Alert.AlertType.ERROR, message);
        alert.showAndWait();
    }

    private void loadPage(String path, String title) throws IOException {
        URL resource = StudentShellController.class.getResource(path);
        if(resource == null){
            throw new IOException("FXML resource not found: " + path);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        Parent page = loader.load();
        if (loader.getController() instanceof RoadmapController controller) {
            controller.setShell(this);
        }
        if (loader.getController() instanceof StudyboardController controller) {
            controller.setShell(this);
        }
        if (loader.getController() instanceof PracticeController controller) {
            controller.setShell(this);
        }
        if (loader.getController() instanceof LibraryController controller) {
            controller.setShell(this);
        }
        if (loader.getController() instanceof ProgressController controller) {
            controller.setShell(this);
        }
        stopLearningAudio();
        contentArea.getChildren().setAll(page);
        pageTitleLabel.setText(title);
    }

    @FXML
    private void initialize() throws IOException {
        try{
            if (!canAccessStudentShell()) {
                throw new IllegalStateException(
                        "Student authentication and completed onboarding are required."
                );
            }

            usernameLabel.setText(SessionManager.getCurrentUser().getDisplayName());
            loadPage("/fxml/student/studyboard.fxml", "Studyboard");
            setActiveButton(studyboardButton);
        }
        catch (SQLException e){
            throw new IllegalStateException("Unable to verify onboarding status.", e);
        }
    }

    private void setActiveButton(Button button){
        if(activeButton != null){
            activeButton.getStyleClass().remove("nav-button-active");
        }
        if(!button.getStyleClass().contains("nav-button-active")){
            button.getStyleClass().add("nav-button-active");
        }
        activeButton = button;
    }

    private boolean canAccessStudentShell() throws SQLException{
        if(!SessionManager.hasRole(UserRole.STUDENT)){
            return false;
        }

        long studentId = SessionManager.getCurrentUser().getId();
        return onboardingService.isComplete(studentId);
    }
}
