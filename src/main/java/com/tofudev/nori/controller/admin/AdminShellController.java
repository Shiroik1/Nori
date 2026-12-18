package com.tofudev.nori.controller.admin;

import com.tofudev.nori.controller.student.StudentShellController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;

public class AdminShellController {

    @FXML
    private StackPane contentArea;

    @FXML
    private Button questionBankButton;

    @FXML
    private Button overviewButton;

    @FXML
    private Button logoutButton;

    @FXML
    private Label pageTitleLabel;

    @FXML
    private Button analyticsButton;

    @FXML
    private Button curriculumButton;

    @FXML
    private Button settingsButton;

    @FXML
    private Button studentsButton;

    @FXML
    private Label usernameLabel;

    @FXML
    private Button activeButton;

    @FXML
    void handleAnalytics(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/analytics.fxml", "Analytics");
        setActiveButton(analyticsButton);
    }

    @FXML
    void handleCurriculum(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/curriculum.fxml", "Curriculum");
        setActiveButton(curriculumButton);
    }

    @FXML
    void handleLogout(ActionEvent event) {

    }

    @FXML
    void handleOverview(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/dashboard.fxml", "Dashboard Overview");
        setActiveButton(overviewButton);
    }

    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/question-bank.fxml", "Question Bank");
        setActiveButton(questionBankButton);
    }

    @FXML
    void handleSettings(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/settings.fxml", "Settings");
        setActiveButton(settingsButton);
    }

    @FXML
    void handleStudents(ActionEvent event) throws IOException {
        loadPage("/fxml/admin/students.fxml", "Students");
        setActiveButton(studentsButton);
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

    private void setActiveButton(Button button){
        if(activeButton != null){
            activeButton.getStyleClass().remove("nav-button-active");
        }
        if(!button.getStyleClass().contains("nav-button-active")){
            button.getStyleClass().add("nav-button-active");
        }
        activeButton = button;
    }

}
