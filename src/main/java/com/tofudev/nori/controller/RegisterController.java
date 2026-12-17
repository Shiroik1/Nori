package com.tofudev.nori.controller;

import com.tofudev.nori.service.AuthService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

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

    @FXML
    void handleBackToLogin(ActionEvent event) {

    }

    @FXML
    void handleRegister(ActionEvent event) {
        AuthService authService = new AuthService();
        try{
            boolean success = authService.register(
                    displayNameField.getText(),
                    usernameField.getText(),
                    passwordField.getText(),
                    confirmPasswordField.getText()
            );

            if(success){
                goToLogin();
            }
            else {
                errorLabel.setText("Registration failed.");
            }
        }
        catch (IllegalArgumentException e){
            errorLabel.setText(e.getMessage());
        }
        catch (SQLException e){
            errorLabel.setText("A database error occurred.");
            e.printStackTrace();
        } catch (IOException e) {
            errorLabel.setText("Account created, but unable to open login page.");
            e.printStackTrace();
        }
    }

    private void goToLogin() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auth/login.fxml"));
        Scene scene = new Scene(loader.load());
        Stage stage = (Stage) errorLabel.getScene().getWindow();
        stage.setScene(scene);
    }

}
