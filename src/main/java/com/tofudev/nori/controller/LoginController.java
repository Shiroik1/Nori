package com.tofudev.nori.controller;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.service.AuthService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    private final AuthService authService = new AuthService();
    private UserRole expectedRole = UserRole.STUDENT;

    @FXML
    private Label errorLabel;

    @FXML
    private Label headingLabel;

    @FXML
    private Hyperlink registerLink;

    @FXML
    private Hyperlink teacherLink;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField usernameField;

    @FXML
    private void handleLogin(){
        String username = usernameField.getText();
        String password = passwordField.getText();

        try{
            User user = authService.login(username,password,expectedRole);
            if(user == null){
                errorLabel.setText("Invalid username or password, or account unavailable.");
                passwordField.clear();
                return;
            }
            errorLabel.setText("Login successful!");
            System.out.println("Welcome, " + user.getDisplayName());
        } catch (SQLException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleRegister() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auth/register.fxml"));
        Scene scene = new Scene(loader.load());
        Stage stage = (Stage) errorLabel.getScene().getWindow();
        stage.setScene(scene);
    }

    @FXML
    private void handleTeacherLogin(){
        if(expectedRole == UserRole.STUDENT){
            expectedRole = UserRole.STAFF;
        }
        else {
            expectedRole = UserRole.STUDENT;
        }
        updateLoginMode();
    }

    private void updateLoginMode(){
        if(expectedRole == UserRole.STUDENT){
            headingLabel.setText("Teacher Sign in");
            teacherLink.setText("Are you a student?");
        }
        else{
            headingLabel.setText("Sign in");
            teacherLink.setText("Are you a teacher?");
        }
        registerLink.setVisible(expectedRole == UserRole.STUDENT);
        registerLink.setManaged(expectedRole == UserRole.STUDENT);
        usernameField.clear();
        passwordField.clear();
        errorLabel.setText("");
    }

}
