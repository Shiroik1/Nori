package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.dao.LessonAssessmentDAO;
import com.tofudev.nori.dao.LessonDAO;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class AssessmentController {
    @FXML
    private Label titleLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private ProgressBar progressBar;
    @FXML
    private VBox contentBox;
    @FXML
    private Button actionButton;
    @FXML
    private Button exitButton;

    private final LessonAssessmentDAO dao = new LessonAssessmentDAO();
    private StudentShellController shell;
    private long lessonId;
    private long attemptId;
    private LessonAssessmentDAO.Question question;
    private ToggleGroup group;
    private MediaPlayer player;

    // Open the selected lesson assessment and load its readiness and history.
    public void start(StudentShellController shell, long lessonId) throws SQLException {
        this.shell = shell;
        this.lessonId = lessonId;
        var lesson = new LessonDAO().findById(lessonId);
        if (lesson == null)
            throw new IllegalArgumentException("Lesson not found.");
        titleLabel.setText(lesson.getTitle() + " · Assessment");
        showOverview();
    }

    // Display assessment readiness and saved attempt history.
    private void showOverview() throws SQLException {
        stopAudio();
        contentBox.getChildren().clear();
        errorLabel.setText("");
        progressBar.setVisible(false);
        progressBar.setManaged(false);
        var status = dao.status(lessonId);
        statusLabel.setText("15 questions · Pass with 12 correct (80%)");
        VBox summary = new VBox(8);
        summary.getStyleClass().add("studyboard-card");
        summary.getChildren().add(label(status.passed() ? "Passed" : "Not yet passed", "learning-heading"));
        summary.getChildren()
                .add(label(status.best() < 0 ? "No submitted attempts" : "Best score: " + status.best() + " / 15",
                        "course-title"));
        if (status.openAttempt() != null)
            summary.getChildren().add(label("You have a saved assessment. Resume to continue.", "muted-text"));
        else if (!status.published())
            summary.getChildren().add(label("Lesson unavailable.", "muted-text"));
        else if (!status.requiredComplete())
            summary.getChildren().add(label("Complete the required study and practice cards first.", "muted-text"));
        else if (status.bankSize() < LessonAssessmentDAO.MIN_BANK)
            summary.getChildren().add(label(
                    "Assessment bank is being prepared (" + status.bankSize() + " / 30 questions).", "muted-text"));
        else
            summary.getChildren().add(label(
                    "Answer each question once. Results and explanations appear after submission.", "muted-text"));
        contentBox.getChildren().add(summary);
        actionButton.setText(status.openAttempt() != null ? "Resume assessment"
                : status.submitted() > 0 ? "Retake assessment" : "Start assessment");
        actionButton.setDisable(!status.canStart());
        actionButton.setOnAction(event -> runSafely(() -> {
            attemptId = dao.startOrResume(lessonId);
            showQuestion();
        }));

        VBox history = new VBox(10);
        history.getStyleClass().add("studyboard-card");
        history.getChildren().add(label("Attempt history", "learning-heading"));
        var attempts = dao.history(lessonId);
        if (attempts.isEmpty())
            history.getChildren().add(label("Your attempts will appear here.", "muted-text"));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
        for (var attempt : attempts) {
            String caption = attempt.score() == null ? "In progress · " + attempt.answered() + " / 15 answered"
                    : (attempt.score() >= LessonAssessmentDAO.PASS ? "Passed" : "Not passed") + " · " + attempt.score()
                            + " / 15";
            VBox details = new VBox(4, label(caption, "learning-heading"),
                    label((attempt.submitted() == null ? attempt.started() : attempt.submitted()).format(format),
                            "muted-text"));
            HBox.setHgrow(details, Priority.ALWAYS);
            Button button = new Button(attempt.score() == null ? "Resume" : "View result");
            button.getStyleClass().add("secondary-button");
            button.setOnAction(event -> runSafely(() -> {
                if (attempt.score() == null) {
                    attemptId = dao.startOrResume(lessonId);
                    showQuestion();
                } else
                    showResult(attempt.id(), attempt.score());
            }));
            button.setDisable(attempt.score() == null && !status.canStart());
            HBox row = new HBox(12, details, button);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            row.getStyleClass().add("section-row");
            history.getChildren().add(row);
        }
        contentBox.getChildren().add(history);
    }

    // Display the next unanswered assessment question.
    private void showQuestion() throws SQLException {
        stopAudio();
        contentBox.getChildren().clear();
        errorLabel.setText("");
        question = dao.next(attemptId);
        if (question == null) {
            showResult(attemptId, dao.finish(attemptId));
            return;
        }
        progressBar.setVisible(true);
        progressBar.setManaged(true);
        progressBar.setProgress((question.number() - 1) / (double) LessonAssessmentDAO.SIZE);
        statusLabel.setText("Question " + question.number() + " of 15 · No feedback until submission");
        VBox card = new VBox(12);
        card.getStyleClass().add("studyboard-card");
        addSupport(card, question);
        card.getChildren().add(label(question.prompt(), "learning-heading"));
        group = new ToggleGroup();
        int number = 0;
        for (String choice : question.choices()) {
            RadioButton option = new RadioButton(choice);
            option.setWrapText(true);
            option.setMaxWidth(Double.MAX_VALUE);
            option.setToggleGroup(group);
            option.setUserData(++number);
            option.getStyleClass().add("learning-option");
            card.getChildren().add(option);
        }
        contentBox.getChildren().add(card);
        actionButton
                .setText(question.number() == LessonAssessmentDAO.SIZE ? "Submit assessment" : "Confirm & continue");
        actionButton.setDisable(true);
        group.selectedToggleProperty().addListener((obs, old, selected) -> actionButton.setDisable(selected == null));
        actionButton.setOnAction(event -> {
            if (group.getSelectedToggle() == null)
                return;
            int choice = (int) group.getSelectedToggle().getUserData();
            if (question.number() == LessonAssessmentDAO.SIZE) {
                Alert confirm = NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                        "Submit the assessment and view your result?");
                if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
                    return;
            }
            actionButton.setDisable(true);
            runSafely(() -> {
                dao.answer(attemptId, question.number(), choice);
                showQuestion();
            });
        });
    }

    // Display the submitted score, answers and explanations.
    private void showResult(long id, int score) throws SQLException {
        stopAudio();
        var answers = dao.review(id);
        contentBox.getChildren().clear();
        progressBar.setVisible(true);
        progressBar.setManaged(true);
        progressBar.setProgress(1);
        statusLabel.setText("Assessment submitted");
        VBox result = new VBox(8);
        result.getStyleClass().add("studyboard-card");
        boolean passed = score >= LessonAssessmentDAO.PASS;
        result.getChildren()
                .addAll(label(passed ? "Lesson assessment passed" : "Keep practising",
                        passed ? "learning-correct" : "learning-incorrect"),
                        label(score + " / 15 · " + Math.round(score * 100.0 / 15) + "%", "course-title"),
                        label("Pass mark: 12 / 15 · " + (15 - score) + " incorrect", "muted-text"));
        contentBox.getChildren().addAll(result, label("Review your answers", "learning-heading"));
        for (var item : answers) {
            var q = item.question();
            VBox details = new VBox(8);
            details.getStyleClass().add("studyboard-card");
            addSupport(details, q);
            details.getChildren().add(label(q.prompt(), "learning-heading"));
            for (int i = 0; i < q.choices().size(); i++) {
                String prefix = (i + 1 == item.selected() ? "Your answer · " : "")
                        + (i + 1 == item.correct() ? "Correct · " : "");
                Label choice = label(prefix + q.choices().get(i), "learning-option");
                if (i + 1 == item.correct())
                    choice.getStyleClass().add("practice-choice-correct");
                else if (i + 1 == item.selected())
                    choice.getStyleClass().add("practice-choice-incorrect");
                details.getChildren().add(choice);
            }
            addText(details, "Explanation", item.explanation());
            addText(details, "Transcript", item.transcript());
            addText(details, "Translation", item.translation());
            TitledPane pane = new TitledPane(
                    "Question " + q.number() + " · " + (item.selected() == item.correct() ? "Correct" : "Incorrect"),
                    details);
            pane.setExpanded(item.selected() != item.correct());
            contentBox.getChildren().add(pane);
        }
        actionButton.setText("Back to assessment history");
        actionButton.setDisable(false);
        actionButton.setOnAction(event -> runSafely(this::showOverview));
    }

    // Display the passage or audio needed to answer the question.
    private void addSupport(VBox box, LessonAssessmentDAO.Question q) {
        if (q.passage() != null && !q.passage().isBlank())
            box.getChildren().add(label(q.passage(), "learning-passage"));
        if (q.audioPath() != null && !q.audioPath().isBlank()) {
            Button play = new Button("Play / Replay");
            play.getStyleClass().add("secondary-button");
            play.setOnAction(event -> playAudio(q.audioPath()));
            box.getChildren().add(play);
        }
    }

    // Append a labeled support field when text is available.
    private void addText(VBox box, String title, String value) {
        if (value != null && !value.isBlank())
            box.getChildren().addAll(label(title, "muted-text"), label(value, "learning-passage"));
    }

    // Construct a styled label for display.
    private Label label(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add(style);
        return label;
    }

    // Play the selected recording.
    private void playAudio(String path) {
        stopAudio();
        try {
            URL url = getClass().getResource(path.startsWith("/") ? path : "/" + path);
            if (url == null)
                throw new IllegalArgumentException("Missing audio");
            player = new MediaPlayer(new Media(url.toExternalForm()));
            player.setOnError(() -> errorLabel.setText("Assessment audio could not be played."));
            player.play();
        } catch (RuntimeException e) {
            errorLabel.setText("Assessment audio is unavailable.");
        }
    }

    // Stop and release the current recording.
    public void stopAudio() {
        if (player != null) {
            player.dispose();
            player = null;
        }
    }

    private boolean dailyMode;

    // Remember whether the assessment was opened from the daily plan.
    public void setDailyMode(boolean dailyMode) {
        this.dailyMode = dailyMode;
        exitButton.setText(dailyMode ? "Return to Studyboard" : "Return to Roadmap");
    }

    // Leave the current activity and return to the appropriate screen.
    @FXML
    private void handleExit() {
        stopAudio();
        if (dailyMode)
            shell.openStudyboard();
        else
            shell.openRoadmap();
    }

    @FunctionalInterface
    private interface SqlAction {
        // Execute the action and keep failures within the current screen.
        void run() throws SQLException;
    }

    // Execute the assessment action and display any recoverable failure.
    private void runSafely(SqlAction action) {
        try {
            action.run();
        } catch (SQLException | IllegalStateException | IllegalArgumentException e) {
            actionButton.setDisable(true);
            errorLabel.setText("Could not continue: " + e.getMessage()
                    + " Return to Roadmap and reopen to recover saved answers.");
            e.printStackTrace();
        }
    }
}
