package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class StudentShellController {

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
    void handleFlashcards(ActionEvent event) throws IOException {
        loadPage("/fxml/student/flashcards.fxml", "Flashcards");
    }

    @FXML
    void handleLibrary(ActionEvent event) throws IOException {
        loadPage("/fxml/student/library.fxml", "Library");
    }

    @FXML
    void handleLogout(ActionEvent event) throws IOException {

    }

    @FXML
    void handlePractice(ActionEvent event) throws IOException {
        loadPage("/fxml/student/practice.fxml", "Practice");
    }

    @FXML
    void handleProgress(ActionEvent event) throws IOException {
        loadPage("/fxml/student/progress.fxml", "Progress");
    }

    @FXML
    void handleRoadmap(ActionEvent event) throws IOException {
        loadPage("/fxml/student/roadmap.fxml", "Roadmap");
    }

    @FXML
    void handleSettings(ActionEvent event) throws IOException {
        loadPage("/fxml/student/settings.fxml", "Settings");
    }

    @FXML
    void handleStudyboard(ActionEvent event) throws IOException {
        loadPage("/fxml/student/studyboard.fxml", "Studyboard");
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
        if(!SessionManager.hasRole(UserRole.STUDENT)){
            throw new IllegalStateException("Unauthorized access.");
        }
        User currentUser = SessionManager.getCurrentUser();
        usernameLabel.setText(currentUser.getDisplayName());
        loadPage("/fxml/student/studyboard.fxml", "Studyboard");
    }
}
