package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.dao.PracticeBatchDAO;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.sql.SQLException;
import java.util.List;

public class PracticeController {
    @FXML
    private Label learnedLabel;
    @FXML
    private Label firstAccuracyLabel;
    @FXML
    private Label mistakesLabel;
    @FXML
    private Label unansweredLabel;
    @FXML
    private Label reviewLabel;
    @FXML
    private Label resumeLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private VBox resumePanel;
    @FXML
    private Button unansweredButton;
    @FXML
    private Button mistakesButton;
    @FXML
    private Button reviewButton;
    @FXML
    private Button roadmapButton;

    private final PracticeBatchDAO dao = new PracticeBatchDAO();
    private StudentShellController shell;
    private PracticeBatchDAO.Batch open;

    // Connect the controller to the shell for navigation.
    public void setShell(StudentShellController shell) {
        this.shell = shell;
        refresh();
    }

    // Reload saved data and update the controls.
    private void refresh() {
        resumePanel.setVisible(false);
        resumePanel.setManaged(false);
        unansweredButton.setDisable(true);
        mistakesButton.setDisable(true);
        reviewButton.setDisable(true);
        errorLabel.setText("");
        if (!SessionManager.hasRole(UserRole.STUDENT))
            return;
        long student = SessionManager.getCurrentUser().getId();
        try {
            List<PracticeBatchDAO.Candidate> cards = dao.candidates(student);
            long attempted = cards.stream().filter(c -> c.firstCorrect() != null).count();
            long firstCorrect = cards.stream().filter(c -> Boolean.TRUE.equals(c.firstCorrect())).count();
            long mistakes = cards.stream().filter(c -> Boolean.FALSE.equals(c.latestCorrect())).count();
            long unanswered = cards.size() - attempted;
            learnedLabel.setText(String.valueOf(cards.size()));
            firstAccuracyLabel.setText(attempted == 0 ? "—" : Math.round(firstCorrect * 100.0 / attempted) + "%");
            mistakesLabel.setText(String.valueOf(mistakes));
            unansweredLabel.setText(unanswered + " available");
            reviewLabel.setText(attempted + " available");
            open = dao.open(student);
            if (open != null) {
                resumeLabel.setText(open.mode().getTitle() + " · " + dao.itemCount(student, open.id()) + " questions");
                resumePanel.setVisible(true);
                resumePanel.setManaged(true);
            } else {
                unansweredButton.setDisable(unanswered == 0);
                mistakesButton.setDisable(mistakes == 0);
                reviewButton.setDisable(attempted == 0);
            }
            roadmapButton.setVisible(cards.isEmpty());
            roadmapButton.setManaged(cards.isEmpty());
        } catch (SQLException e) {
            errorLabel.setText(
                    "Unable to load practice. Run database/10_practice_batches.sql and check the database connection.");
            e.printStackTrace();
        }
    }

    // Start a practice batch of unanswered questions.
    @FXML
    private void handleUnanswered() {
        shell.openPracticeSession(PracticeMode.UNANSWERED);
    }

    // Start a practice batch of previous mistakes.
    @FXML
    private void handleMistakes() {
        shell.openPracticeSession(PracticeMode.MISTAKES);
    }

    // Start a practice batch of previously answered questions.
    @FXML
    private void handleReview() {
        shell.openPracticeSession(PracticeMode.REVIEW);
    }

    // Resume the existing unfinished practice batch.
    @FXML
    private void handleResume() {
        shell.openPracticeSession(null);
    }

    // Handle navigation to the roadmap view.
    @FXML
    private void handleRoadmap() {
        shell.openRoadmap();
    }

    // Confirm ending the unfinished practice batch.
    @FXML
    private void handleEnd() {
        if (open == null || !SessionManager.hasRole(UserRole.STUDENT))
            return;
        Alert alert = NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                "End this unfinished batch? Your submitted answers are kept.");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
            return;
        try {
            dao.endEarly(SessionManager.getCurrentUser().getId(), open.id());
            refresh();
        } catch (SQLException e) {
            errorLabel.setText("Could not end the batch. Please try again.");
        }
    }
}
