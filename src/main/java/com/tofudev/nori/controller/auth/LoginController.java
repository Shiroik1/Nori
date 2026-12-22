package com.tofudev.nori.controller.auth;

import com.tofudev.nori.database.DatabaseConnection;
import javafx.concurrent.Task;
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
    private Hyperlink connectionCheck;
    @FXML
    private Label connectionStatus;

    // Check the configured database in the background and show the result.
    @FXML
    private void checkConnection() {
        connectionCheck.setDisable(true);
        connectionStatus.setManaged(true);
        connectionStatus.setVisible(true);
        connectionStatus.setText("Checking the classroom database…");
        var check = new Task<String>() {
            // Check whether the configured database can read the N5 course record.
            @Override
            protected String call() throws SQLException {
                String address = DatabaseConnection.endpoint();
                try (var db = DatabaseConnection.getConnection();
                        var statement = db.prepareStatement("SELECT 1 FROM courses WHERE code='N5'");
                        var rows = statement.executeQuery()) {
                    return rows.next() ? "Connected to " + address : "Connected, but N5 is missing.";
                }
            }
        };
        check.setOnSucceeded(e -> {
            connectionStatus.setText(check.getValue());
            connectionCheck.setDisable(false);
        });
        check.setOnFailed(e -> {
            var cause = check.getException();
            connectionStatus.setText(cause instanceof SQLException sql && sql.getSQLState() == null
                    && sql.getMessage() != null && sql.getMessage().contains("NORI_DB_") ? sql.getMessage()
                            : "Connection failed. Check the server address, network and database account.");
            connectionCheck.setDisable(false);
        });
        Thread.ofPlatform().daemon().name("connection-check").start(check);
    }

    // Authenticate the account and open the appropriate workspace.
    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        try {
            User user = authService.login(username, password, expectedRole);
            if (user == null) {
                errorLabel.setText("Invalid username or password, or account unavailable.");
                passwordField.clear();
                return;
            }
            SessionManager.startSession(user);
            switch (user.getRole()) {
            case STUDENT -> {
                boolean completed = onboardingService.isComplete(user.getId());

                if (completed) {
                    NavigationUtil.navigate("/fxml/student/student-shell.fxml");
                } else {
                    NavigationUtil.navigate("/fxml/student/onboarding.fxml");
                }
            }
            case STAFF -> NavigationUtil.navigate("/fxml/admin/admin-shell.fxml");
            }
        } catch (SQLException e) {
            SessionManager.endSession();
            errorLabel.setText("Unable to sign in. Check the database connection and try again.");
        } catch (IOException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    // Open registration or submit the completed registration form.
    @FXML
    private void handleRegister() throws IOException {
        NavigationUtil.navigate("/fxml/auth/register.fxml");
    }

    // Switch between student and staff sign-in modes.
    @FXML
    private void handleTeacherLogin() {
        expectedRole = expectedRole == UserRole.STUDENT ? UserRole.STAFF : UserRole.STUDENT;
        updateLoginMode();
    }

    // Update sign-in controls for the selected student or staff role.
    private void updateLoginMode() {
        boolean isStudent = expectedRole == UserRole.STUDENT;

        headingLabel.setText(isStudent ? "Sign in" : "Teacher Sign in");

        teacherLink.setText(isStudent ? "Are you a teacher?" : "Are you a student?");

        registerLink.setVisible(expectedRole == UserRole.STUDENT);
        registerLink.setManaged(expectedRole == UserRole.STUDENT);
        usernameField.clear();
        passwordField.clear();
        errorLabel.setText("");
    }

}
