package com.tofudev.nori.controller;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class StudyboardController implements Initializable {

    @FXML
    private Button logoutButton;

    @FXML
    private Label welcomeLabel;

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        if(!SessionManager.hasRole(UserRole.STUDENT)){
            throw new IllegalStateException("Unauthorized access to studyboard.");
        }

        User currentUser = SessionManager.getCurrentUser();
        welcomeLabel.setText("Welcome, " + currentUser.getDisplayName());
    }

    @FXML
    void handleLogout(ActionEvent event) throws IOException {
        SessionManager.endSession();
        NavigationUtil.navigate("/fxml/auth/login.fxml");
    }
}
