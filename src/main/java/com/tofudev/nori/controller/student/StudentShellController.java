package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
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
        loadPage("/fxml/student/flashcards.fxml", "Flashcards");
        setActiveButton(flashcardsButton);
    }

    @FXML
    void handleLibrary(ActionEvent event) throws IOException {
        loadPage("/fxml/student/library.fxml", "Library");
        setActiveButton(libraryButton);
    }

    @FXML
    void handleLogout(ActionEvent event) throws IOException {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Logout");
        alert.setHeaderText("Sure you wanna log out?");
        alert.setContentText("You will be back to the login page.");

        if(alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK){
            return;
        }

        SessionManager.endSession();
        NavigationUtil.navigate("/fxml/auth/login.fxml");
    }

    @FXML
    void handlePractice(ActionEvent event) throws IOException {
        loadPage("/fxml/student/practice.fxml", "Practice");
        setActiveButton(practiceButton);
    }

    @FXML
    void handleProgress(ActionEvent event) throws IOException {
        loadPage("/fxml/student/progress.fxml", "Progress");
        setActiveButton(progressButton);
    }

    @FXML
    void handleRoadmap(ActionEvent event) throws IOException {
        loadPage("/fxml/student/roadmap.fxml", "Roadmap");
        setActiveButton(roadmapButton);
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

    private void loadPage(String path, String title) throws IOException {
        URL resource = StudentShellController.class.getResource(path);
        if(resource == null){
            throw new IOException("FXML resource not found: " + path);
        }

        try{
            FXMLLoader loader = new FXMLLoader(resource);
            Parent page = loader.load();
            contentArea.getChildren().setAll(page);
            pageTitleLabel.setText(title);
        }
        catch (IOException e){
            e.printStackTrace();
        }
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
