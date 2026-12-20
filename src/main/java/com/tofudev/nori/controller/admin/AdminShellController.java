package com.tofudev.nori.controller.admin;


import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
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

public class AdminShellController {

    @FXML
    private StackPane contentArea;
    private CurriculumController editor;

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
    @FXML private Button classesButton,reportsButton;

    @FXML private void handleClasses() throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/classes.fxml","Classes");
        setActiveButton(classesButton);
    }
    @FXML private void handleReports() throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/monitoring.fxml","Reports");
        setActiveButton(reportsButton);
    }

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
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/monitoring.fxml", "Analytics");
        setActiveButton(analyticsButton);
    }

    @FXML
    void handleCurriculum(ActionEvent event) throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/curriculum.fxml", "Curriculum");
        setActiveButton(curriculumButton);
    }

    @FXML
    void handleLogout(ActionEvent event) throws IOException {
        Alert alert = NavigationUtil.alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Logout");
        alert.setHeaderText("Log out and discard unsaved edits?");
        alert.setContentText("You will be back to the login page.");

        if(alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK){
            return;
        }

        SessionManager.endSession();
        NavigationUtil.navigate("/fxml/auth/login.fxml");
    }

    @FXML
    void handleOverview(ActionEvent event) throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/monitoring.fxml", "Dashboard Overview");
        setActiveButton(overviewButton);
    }

    @FXML
    void handleQuestionBank(ActionEvent event) throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/question-bank.fxml", "Question Bank");
        setActiveButton(questionBankButton);
    }

    @FXML
    void handleSettings(ActionEvent event) throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/settings.fxml", "Settings");
        setActiveButton(settingsButton);
    }

    @FXML
    void handleStudents(ActionEvent event) throws IOException {
        if(editor!=null && !editor.canLeave()) return;
        loadPage("/fxml/admin/monitoring.fxml", "Students");
        setActiveButton(studentsButton);
    }

    @FXML
    private void initialize() throws IOException {
        if(!SessionManager.hasRole(UserRole.STAFF)){
            throw new IllegalStateException("Unauthorized access.");
        }
        User currentUser = SessionManager.getCurrentUser();
        usernameLabel.setText(currentUser.getDisplayName());
        for(Button button:new Button[]{classesButton,curriculumButton,questionBankButton,settingsButton}) {
            button.setVisible(currentUser.isSystemAdmin());
            button.setManaged(currentUser.isSystemAdmin());
        }
        loadPage("/fxml/admin/monitoring.fxml", "Dashboard Overview");
        setActiveButton(overviewButton);
    }

    private void loadPage(String path, String title) throws IOException {
        URL resource = AdminShellController.class.getResource(path);
        if(resource == null){
            throw new IOException("FXML resource not found: " + path);
        }

        try{
            FXMLLoader loader = new FXMLLoader(resource);
            Parent page = loader.load();
            if(loader.getController() instanceof MonitoringController controller) controller.start(title);
            editor=loader.getController() instanceof CurriculumController e ? e : null;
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
