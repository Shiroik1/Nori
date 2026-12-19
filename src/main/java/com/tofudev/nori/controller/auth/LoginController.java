package com.tofudev.nori.controller.auth;

import com.tofudev.nori.model.User;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.service.AuthService;
import com.tofudev.nori.service.OnboardingService;
import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

public class LoginController {

    private final AuthService authService = new AuthService();
    private final OnboardingService onboardingService = new OnboardingService();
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
            SessionManager.startSession(user);
            switch (user.getRole()){
                case STUDENT -> {
                    boolean completed = onboardingService.isComplete(user.getId());

                    if(completed){
                        NavigationUtil.navigate("/fxml/student/student-shell.fxml");
                    }
                    else{
                        NavigationUtil.navigate("/fxml/student/onboarding.fxml");
                    }
                }
                case STAFF -> NavigationUtil.navigate("/fxml/admin/admin-shell.fxml");
            }
        } catch (SQLException e) {
            errorLabel.setText(e.getMessage());
        } catch (IOException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleRegister() throws IOException {
        NavigationUtil.navigate("/fxml/auth/register.fxml");
    }

    @FXML
    private void handleTeacherLogin(){
        expectedRole = expectedRole == UserRole.STUDENT ? UserRole.STAFF : UserRole.STUDENT;
        updateLoginMode();
    }

    private void updateLoginMode(){
        boolean isStudent = expectedRole == UserRole.STUDENT;

        headingLabel.setText(
                isStudent ? "Sign in" : "Teacher Sign in"
        );

        teacherLink.setText(
                isStudent ? "Are you a teacher?" : "Are you a student?"
        );

        registerLink.setVisible(expectedRole == UserRole.STUDENT);
        registerLink.setManaged(expectedRole == UserRole.STUDENT);
        usernameField.clear();
        passwordField.clear();
        errorLabel.setText("");
    }

}
