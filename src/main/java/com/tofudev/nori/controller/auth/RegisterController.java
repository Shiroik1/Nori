package com.tofudev.nori.controller.auth;

import com.tofudev.nori.service.AuthService;
import com.tofudev.nori.util.NavigationUtil;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

public class RegisterController {

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private TextField displayNameField;

    @FXML
    private Label errorLabel;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button registerButton;

    @FXML
    private TextField usernameField;

    // Handle navigation to the back to login view.
    @FXML
    void handleBackToLogin(ActionEvent event) throws IOException {
        NavigationUtil.navigate("/fxml/auth/login.fxml");
    }

    // Open registration or submit the completed registration form.
    @FXML
    void handleRegister(ActionEvent event) {
        AuthService authService = new AuthService();
        try {
            boolean success = authService.register(displayNameField.getText(), usernameField.getText(),
                    passwordField.getText(), confirmPasswordField.getText());

            if (success) {
                NavigationUtil.navigate("/fxml/auth/login.fxml");
            } else {
                errorLabel.setText("Registration failed.");
            }
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
        } catch (SQLException e) {
            errorLabel.setText("A database error occurred.");
            e.printStackTrace();
        } catch (IOException e) {
            errorLabel.setText("Account created, but unable to open login page.");
            e.printStackTrace();
        }
    }
}
