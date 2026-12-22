package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.VoicePlayer;
import com.tofudev.nori.model.*;
import com.tofudev.nori.service.N5Listening;
import com.tofudev.nori.service.LearningSessionService;
import com.tofudev.nori.service.StudyContentService;
import com.tofudev.nori.service.FlashcardService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.text.TextAlignment;

import java.sql.SQLException;

public class LearningSessionController {
    @FXML
    private VBox cardContainer;
    @FXML
    private ScrollPane cardScroll;
    @FXML
    private Label positionLabel;
    @FXML
    private Label progressLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private ProgressBar progressBar;
    @FXML
    private Button backButton;
    @FXML
    private Button exitButton;
    @FXML
    private Button continueButton;

    private final LearningSessionService service = new LearningSessionService();
    private final FlashcardService flashcards = new FlashcardService();
    private final DeckPicker decks = new DeckPicker();
    private StudentShellController shell;
    private ToggleGroup answerGroup;
    private final VoicePlayer voice = new VoicePlayer();
    private boolean libraryMode;
    private boolean dailyMode;

    // Start or resume the selected lesson section and display its first card.
    public void start(StudentShellController shell, long sectionId, boolean resume) throws SQLException {
        this.shell = shell;
        service.start(sectionId, resume);
        renderCard();
    }

    // Load a practice batch and display the current question.
    public void startPractice(StudentShellController shell, PracticeMode mode) throws SQLException {
        this.shell = shell;
        service.startPractice(mode);
        exitButton.setText("Return to Practice");
        renderCard();
    }

    // Open the next daily task group as a learning session.
    public void startDaily(StudentShellController shell,
            java.util.List<com.tofudev.nori.dao.DailyPlanDAO.Entry> entries) throws SQLException {
        this.shell = shell;
        dailyMode = true;
        service.startDaily(entries);
        exitButton.setText("Return to Studyboard");
        renderCard();
    }

    // Display previously studied content in review-only mode.
    public void startLibrary(StudentShellController shell, long cardId) throws SQLException {
        this.shell = shell;
        SessionCard card = new StudyContentService().libraryCard(cardId);
        libraryMode = true;
        positionLabel.setText(card.getCard().getTitle());
        progressLabel.setText("Studied material · Review only");
        progressBar.setVisible(false);
        progressBar.setManaged(false);
        exitButton.setText("Return to Library");
        backButton.setVisible(false);
        backButton.setManaged(false);
        continueButton.setText("Done");
        renderStudy(card);
    }

    // Reset the view and display the current study or practice card.
    private void renderCard() {
        cardScroll.setVvalue(0);
        stopAudio();
        cardContainer.getChildren().clear();
        errorLabel.setText("");
        answerGroup = null;
        int total = service.getTotalCards();
        progressBar.setProgress(total == 0 ? 0 : (double) service.getCompletedCount() / total);
        progressLabel.setText(service.getCompletedCount() + " / " + total
                + (service.isPracticeBatch() ? " questions answered" : " cards completed"));
        backButton.setDisable(service.isFinished() || !service.canGoBack());
        continueButton.setDisable(false);
        continueButton.setText(service.getIndex() + 1 == total ? "Finish session" : "Next card  →");

        if (service.isFinished()) {
            positionLabel.setText("Session complete");
            Label heading = label(service.isPracticeBatch() ? "Practice complete!" : "All cards completed!",
                    "page-title");
            Label estimate = label("Estimated workload: "
                    + service.getEstimatedMinutes().stripTrailingZeros().toPlainString() + " min", "muted-text");
            String accuracy = service.getAnsweredCount() == 0 ? "No new practice answers in this session."
                    : (service.isPracticeBatch() ? "Batch accuracy: " : "Session accuracy: ")
                            + service.getCorrectCount() + " / " + service.getAnsweredCount();
            cardContainer.getChildren().addAll(heading, estimate, label(accuracy, "learning-heading"));
            if (service.isPracticeBatch())
                add((service.getAnsweredCount() - service.getCorrectCount())
                        + " incorrect · Review mistakes from Practice", "muted-text");
            continueButton.setText("Done");
            return;
        }

        positionLabel.setText(service.getSectionTitle() + "  ·  Card " + (service.getIndex() + 1) + " of " + total);
        SessionCard current = service.getCurrentCard();
        if (current.isPractice())
            renderPractice(current);
        else
            renderStudy(current);
    }

    // Show the appropriate learning material and actions for each content type.
    private void renderStudy(SessionCard card) {
        switch (card.content()) {
        case KanaContent k -> {
            add(service.getStudyTip(), "learning-tip");
            add(k.getCharacterText(), k.getCharacterText().length() > 3 ? "course-title" : "kana-character");
            add(k.getReading(), "page-title");
            if (!k.getCharacterText().equals(k.getExampleWord()))
                add(k.getExampleWord(), "learning-heading");
            add(k.getExampleMeaning(), "muted-text");
            if (k.audioPath() != null && !k.audioPath().isBlank())
                audio(k.audioPath());
            else if (k.getExampleWord() != null) {
                Button play = new Button("Listen to example");
                play.getStyleClass().add("secondary-button");
                play.setOnAction(event -> speak(k.getExampleWord()));
                cardContainer.getChildren().add(play);
            }
        }
        case VocabularyContent v -> {
            add(v.partOfSpeech(), "muted-text");
            addCentered(RubyText.word(v.word(), v.reading(), "course-title"));
            if (!v.word().equals(v.reading()))
                reveal("Reading", v.reading());
            add(v.meaning(), "learning-heading");
            audio(v.audioPath());
        }
        case GrammarContent g -> {
            addCentered(RubyText.passage(g.patternText(), "course-title"));
            add(g.meaning(), "learning-heading");
            addJapanese(g.formation(), "learning-tip");
            addJapanese(g.explanation(), "muted-text");
        }
        case KanjiContent k -> {
            add(k.characterText(), "kana-character");
            add(k.meanings(), "learning-heading");
            reveal("Kun’yomi", k.kunyomi());
            reveal("On’yomi", k.onyomi());
            if (k.strokeCount() != null)
                add(k.strokeCount() + " strokes", "muted-text");
        }
        case ReadingContent r -> {
            addJapanese(r.passage(), "learning-passage");
            reveal("Reading support", r.readingSupport());
            reveal("Translation", r.translation());
        }
        case ListeningContent l -> {
            add(l.audioPath().startsWith("/audio/n5/Kaiwa/") ? "Kaiwa  ·  Conversation" : "Listen and respond",
                    "learning-heading");
            listeningAudio(l);
            reveal("Transcript", l.transcript());
            reveal("Translation", l.translation());
        }
        default -> throw new IllegalStateException("Unknown study card.");
        }
        if (card.content() instanceof VocabularyContent || card.content() instanceof KanjiContent)
            addDeckPicker("Add to deck", flashcards.draft(card));
        if (card.content() instanceof KanaContent kana && kana.getExampleWord() != null
                && !kana.getExampleWord().isBlank() && kana.getExampleMeaning() != null
                && !kana.getExampleMeaning().isBlank())
            addDeckPicker("Save example word",
                    new FlashcardService.Draft("Vocabulary", kana.getExampleWord(), kana.getExampleMeaning()));
        int exampleNumber = 0;
        for (CardExample example : card.examples()) {
            if (card.content() instanceof KanjiContent) {
                if (exampleNumber == 0)
                    add("Base word", "learning-heading");
                if (exampleNumber == 1)
                    add("Connected words", "learning-heading");
                exampleNumber++;
            }
            addCentered(RubyText.word(example.japaneseText(), example.reading(), "learning-passage"));
            reveal("Reading", example.reading());
            add(example.englishText(), "muted-text");
            if (card.content() instanceof KanjiContent)
                addDeckPicker("Save word", new FlashcardService.Draft("Vocabulary", example.japaneseText(),
                        (example.reading() == null ? "" : example.reading() + "\n") + example.englishText()));
        }
    }

    // Add a control for saving the current word to a flashcard deck.
    private void addDeckPicker(String action, FlashcardService.Draft draft) {
        cardContainer.getChildren().add(decks.picker(action, draft));
    }

    // Display the supplied learning node in the center of the card.
    private void addCentered(RubyText text) {
        text.setTextAlignment(TextAlignment.CENTER);
        cardContainer.getChildren().add(text);
    }

    // Render Japanese material with available furigana.
    private void addJapanese(String text, String style) {
        if (text != null && !text.isBlank())
            cardContainer.getChildren().add(RubyText.passage(text, style));
    }

    // Display nonblank text using the requested style.
    private void add(String text, String style) {
        if (text != null && !text.isBlank())
            cardContainer.getChildren().add(label(text, style));
    }

    // Create an expandable panel for optional reading or translation support.
    private void reveal(String heading, String text) {
        if (text == null || text.isBlank())
            return;
        TitledPane pane = new TitledPane(heading,
                heading.equals("Transcript") ? RubyText.passage(text, "learning-passage")
                        : label(text, "learning-passage"));
        pane.setMaxWidth(560);
        pane.setExpanded(false);
        cardContainer.getChildren().add(pane);
    }

    // Add a playback control when a recording path is available.
    private void audio(String path) {
        if (path == null || path.isBlank())
            return;
        Button button = new Button("Play / Replay");
        button.getStyleClass().add("secondary-button");
        button.setOnAction(event -> playAudio(path));
        cardContainer.getChildren().add(button);
    }

    // Resolve the recording for a listening card and display playback controls.
    private void listeningAudio(ListeningContent listening) {
        String path = N5Listening.resolveAudio(listening.audioPath(), listening.transcript());
        var play = new Button("Play / Replay");
        var stop = new Button("Stop");
        play.getStyleClass().add("secondary-button");
        stop.getStyleClass().add("secondary-button");
        play.setOnAction(event -> {
            if (N5Listening.VOICE.equals(path))
                speak(listening.transcript());
            else
                playAudio(path);
        });
        stop.setOnAction(event -> stopAudio());
        var controls = new HBox(8, play, stop);
        controls.setAlignment(Pos.CENTER);
        cardContainer.getChildren().add(controls);
    }

    // Play Japanese pronunciation using system speech.
    private void speak(String text) {
        stopAudio();
        voice.play(text, errorLabel);
    }

    // Display choices, grading feedback and answer-review support.
    private void renderPractice(SessionCard current) {
        if (current.content() instanceof ReadingContent reading)
            addJapanese(reading.passage(), "learning-passage");
        if (current.content() instanceof ListeningContent listening)
            listeningAudio(listening);
        cardContainer.getChildren().addAll(label("Practice", "muted-text"),
                label(current.getPracticeQuestion().getQuestionText(), "learning-heading"));
        answerGroup = new ToggleGroup();
        PracticeOption submitted = service.getCurrentAnswer();
        VBox options = new VBox(10);
        options.setMaxWidth(480);
        for (PracticeOption option : current.getOptions()) {
            RadioButton button = new RadioButton(option.getOptionText());
            button.setWrapText(true);
            button.setToggleGroup(answerGroup);
            button.setUserData(option.getId());
            button.setMaxWidth(Double.MAX_VALUE);
            button.getStyleClass().add("learning-option");
            if (submitted != null) {
                if (option.isCorrect())
                    button.getStyleClass().add("practice-choice-correct");
                else if (option.getId() == submitted.getId())
                    button.getStyleClass().add("practice-choice-incorrect");
                button.setDisable(true);
                button.setSelected(option.getId() == submitted.getId());
            }
            options.getChildren().add(button);
        }
        cardContainer.getChildren().add(options);

        // Require a choice before enabling grading, then show feedback for saved answers.
        if (submitted == null) {
            continueButton.setText("Check Answer");
            continueButton.setDisable(true);
            answerGroup.selectedToggleProperty()
                    .addListener((observable, oldValue, selected) -> continueButton.setDisable(selected == null));
        } else {
            Label feedback = label(submitted.isCorrect() ? "Correct!" : "Not quite.",
                    submitted.isCorrect() ? "learning-correct" : "learning-incorrect");
            cardContainer.getChildren().add(feedback);
            if (!submitted.isCorrect()) {
                current.getOptions().stream().filter(PracticeOption::isCorrect).findFirst()
                        .ifPresent(correct -> cardContainer.getChildren()
                                .add(label("Correct answer: " + correct.getOptionText(), "learning-heading")));
            }
            if (current.content() instanceof ListeningContent listening) {
                reveal("Transcript", listening.transcript());
                reveal("Translation", listening.translation());
            }
            String explanation = current.getPracticeQuestion().getExplanation();
            if (explanation != null && !explanation.isBlank())
                cardContainer.getChildren().add(label(explanation, "muted-text"));
        }
    }

    // Save study progress, check a practice answer or advance to the next card.
    @FXML
    private void handleContinue() {
        if (libraryMode) {
            handleExit();
            return;
        }
        if (service.isFinished()) {
            handleExit();
            return;
        }
        try {
            if (!service.getCurrentCard().isPractice())
                service.confirmLearning();
            else if (service.getCurrentAnswer() != null)
                service.nextPractice();
            else {
                if (answerGroup.getSelectedToggle() == null)
                    return;
                service.submitAnswer((long) answerGroup.getSelectedToggle().getUserData());
                renderCard();
                cardScroll.setVvalue(1);
                return;
            }
            renderCard();
        } catch (SQLException e) {
            errorLabel.setText("Could not save progress. Return and resume to check saved progress.");
            // Avoid automatically re-submitting an attempt with an unknown commit outcome.
            continueButton.setDisable(true);
            backButton.setDisable(true);
            e.printStackTrace();
        } catch (IllegalStateException | IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    // Move backward and redraw the previous card.
    @FXML
    private void handleBack() {
        service.back();
        renderCard();
    }

    // Stop audio and return to the originating study screen.
    @FXML
    private void handleExit() {
        stopAudio();
        if (dailyMode)
            shell.openStudyboard();
        else if (libraryMode)
            shell.openLibrary();
        else if (service.isPracticeBatch())
            shell.openPractice();
        else
            shell.openRoadmap();
    }

    // Release active learning audio before changing screens or cards.
    public void stopAudio() {
        voice.stop();
    }

    // Play a classpath recording for the current card.
    private void playAudio(String path) {
        voice.recording(path, errorLabel);
    }

    // Construct a styled label for display.
    private Label label(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }
}
