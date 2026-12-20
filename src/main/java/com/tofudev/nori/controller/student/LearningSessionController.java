package com.tofudev.nori.controller.student;

import com.tofudev.nori.model.*;
import com.tofudev.nori.util.JapaneseSpeech;
import javafx.application.Platform;
import java.io.IOException;
import com.tofudev.nori.service.LearningSessionService;
import com.tofudev.nori.service.StudyContentService;
import com.tofudev.nori.service.FlashcardService;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.sql.SQLException;

public class LearningSessionController {
    @FXML private VBox cardContainer;
    @FXML private Label positionLabel;
    @FXML private Label progressLabel;
    @FXML private Label errorLabel;
    @FXML private ProgressBar progressBar;
    @FXML private Button backButton;
    @FXML private Button exitButton;
    @FXML private Button continueButton;

    private final LearningSessionService service = new LearningSessionService();
    private final FlashcardService flashcards = new FlashcardService();
    private String preferredDeck;
    private StudentShellController shell;
    private ToggleGroup answerGroup;
    private MediaPlayer player;
    private Process speech;
    private boolean libraryMode;
    private boolean dailyMode;

    public void start(StudentShellController shell, long sectionId, boolean resume) throws SQLException {
        this.shell = shell;
        service.start(sectionId, resume);
        renderCard();
    }

    public void startPractice(StudentShellController shell,PracticeMode mode) throws SQLException {
        this.shell=shell;
        service.startPractice(mode);
        exitButton.setText("Return to Practice");
        renderCard();
    }

    public void startDaily(StudentShellController shell,java.util.List<com.tofudev.nori.dao.DailyPlanDAO.Entry> entries) throws SQLException {
        this.shell=shell;
        dailyMode=true;
        service.startDaily(entries);
        exitButton.setText("Return to Studyboard");
        renderCard();
    }

    public void startLibrary(StudentShellController shell,long cardId) throws SQLException {
        this.shell=shell;
        SessionCard card=new StudyContentService().libraryCard(cardId);
        libraryMode=true;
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

    private void renderCard() {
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
        continueButton.setText("Continue");

        if (service.isFinished()) {
            positionLabel.setText("Session complete");
            Label heading = label(service.isPracticeBatch() ? "Practice complete!" : "All cards completed!", "page-title");
            Label estimate = label("Estimated workload: " + service.getEstimatedMinutes().stripTrailingZeros().toPlainString() + " min", "muted-text");
            String accuracy = service.getAnsweredCount() == 0 ? "No new practice answers in this session."
                    : (service.isPracticeBatch() ? "Batch accuracy: " : "Session accuracy: ")
                    + service.getCorrectCount() + " / " + service.getAnsweredCount();
            cardContainer.getChildren().addAll(heading, estimate, label(accuracy, "learning-heading"));
            if (service.isPracticeBatch()) add((service.getAnsweredCount()-service.getCorrectCount())
                    +" incorrect · Review mistakes from Practice", "muted-text");
            continueButton.setText("Done");
            return;
        }

        positionLabel.setText(service.getSectionTitle() + "  ·  Card " + (service.getIndex() + 1) + " of " + total);
        SessionCard current = service.getCurrentCard();
        if (current.isPractice()) renderPractice(current);
        else renderStudy(current);
    }

    private void renderStudy(SessionCard card) {
        switch (card.content()) {
            case KanaContent k -> {
                add(service.getStudyTip(), "learning-tip");
                add(k.getCharacterText(), k.getCharacterText().length() > 3 ? "course-title" : "kana-character");
                add(k.getReading(), "page-title");
                if (!k.getCharacterText().equals(k.getExampleWord())) add(k.getExampleWord(), "learning-heading");
                add(k.getExampleMeaning(), "muted-text");
                if (k.audioPath() != null && !k.audioPath().isBlank()) audio(k.audioPath());
                else if (k.getExampleWord() != null) {
                    Button play = new Button("Listen to example");
                    play.getStyleClass().add("secondary-button");
                    play.setOnAction(event -> speak(k.getExampleWord()));
                    cardContainer.getChildren().add(play);
                }
            }
            case VocabularyContent v -> {
                add(v.partOfSpeech(), "muted-text");
                add(v.word(), "course-title");
                reveal("Reading", v.reading());
                add(v.meaning(), "learning-heading");
                audio(v.audioPath());
            }
            case GrammarContent g -> {
                add(g.patternText(), "course-title");
                add(g.meaning(), "learning-heading");
                add(g.formation(), "learning-tip");
                add(g.explanation(), "muted-text");
            }
            case KanjiContent k -> {
                add(k.characterText(), "kana-character");
                add(k.meanings(), "learning-heading");
                reveal("On reading", k.onyomi());
                reveal("Kun reading", k.kunyomi());
                if (k.strokeCount() != null) add(k.strokeCount() + " strokes", "muted-text");
            }
            case ReadingContent r -> {
                add(r.passage(), "learning-passage");
                reveal("Reading support", r.readingSupport());
                reveal("Translation", r.translation());
            }
            case ListeningContent l -> {
                add("Listen to the recording", "learning-heading");
                audio(l.audioPath());
                reveal("Transcript", l.transcript());
                reveal("Translation", l.translation());
            }
            default -> throw new IllegalStateException("Unknown study card.");
        }
        if(card.content() instanceof VocabularyContent || card.content() instanceof KanjiContent)
            addDeckPicker("Add to deck",flashcards.draft(card));
        if(card.content() instanceof KanaContent kana && kana.getExampleWord()!=null && !kana.getExampleWord().isBlank()
                && kana.getExampleMeaning()!=null && !kana.getExampleMeaning().isBlank())
            addDeckPicker("Save example word",new FlashcardService.Draft("Vocabulary",kana.getExampleWord(),kana.getExampleMeaning()));
        for (CardExample example : card.examples()) {
            add(example.japaneseText(), "learning-passage");
            reveal("Reading", example.reading());
            add(example.englishText(), "muted-text");
        }
    }

    private void addDeckPicker(String action, FlashcardService.Draft draft) {
        Button open=new Button(action);
        open.getStyleClass().add("secondary-button");
        HBox controls=new HBox(8,open);
        controls.setAlignment(Pos.CENTER);
        Label feedback=label("","muted-text");
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());
        cardContainer.getChildren().addAll(controls,feedback);
        open.setOnAction(event->{
            ComboBox<String> deck=new ComboBox<>();
            try {
                deck.getItems().setAll(flashcards.personalDecks());
            } catch(SQLException | IllegalStateException ex) {
                feedback.setText("Unable to load decks. Check your connection and database script 14.");
                return;
            }
            deck.setEditable(true);
            deck.setPrefWidth(235);
            deck.setPromptText("Choose or type a deck");
            deck.setValue(preferredDeck==null?draft.deck():preferredDeck);
            Button save=new Button("Save");
            save.getStyleClass().add("primary-button");
            Button cancel=new Button("Cancel");
            cancel.getStyleClass().add("secondary-button");
            cancel.setOnAction(e->{controls.getChildren().setAll(open);feedback.setText("");});
            save.setOnAction(e->{
                try {
                    String name=deck.getEditor().getText().strip();
                    boolean added=flashcards.addWord(name,draft);
                    preferredDeck=name;
                    feedback.setText((added?"Saved to ":"Already in ")+name+".");
                    controls.getChildren().setAll(open);
                } catch(IllegalArgumentException | IllegalStateException ex) {
                    feedback.setText(ex.getMessage());
                } catch(SQLException ex) {
                    feedback.setText("Could not confirm the save. Retry when connected.");
                }
            });
            feedback.setText("Choose a personal deck or type a new name.");
            controls.getChildren().setAll(deck,save,cancel);
        });
    }

    private void add(String text, String style) {
        if (text != null && !text.isBlank()) cardContainer.getChildren().add(label(text, style));
    }

    private void reveal(String heading, String text) {
        if (text == null || text.isBlank()) return;
        TitledPane pane = new TitledPane(heading, label(text, "learning-passage"));
        pane.setMaxWidth(560);
        pane.setExpanded(false);
        cardContainer.getChildren().add(pane);
    }

    private void audio(String path) {
        if (path == null || path.isBlank()) return;
        Button button = new Button("Play / Replay");
        button.getStyleClass().add("secondary-button");
        button.setOnAction(event -> playAudio(path));
        cardContainer.getChildren().add(button);
    }

    private void speak(String text) {
        stopAudio();
        errorLabel.setText("");
        try {
            speech = JapaneseSpeech.speak(text);
            speech.onExit().thenAccept(process -> Platform.runLater(() -> {
                if (speech == process && process.exitValue() != 0) errorLabel.setText("Japanese voice unavailable.");
            }));
        } catch (IOException e) {
            errorLabel.setText("A Japanese system voice is required.");
        }
    }

    private void renderPractice(SessionCard current) {
        if (current.content() instanceof ReadingContent reading) add(reading.passage(), "learning-passage");
        if (current.content() instanceof ListeningContent listening) audio(listening.audioPath());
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
                if (option.isCorrect()) button.getStyleClass().add("practice-choice-correct");
                else if (option.getId()==submitted.getId()) button.getStyleClass().add("practice-choice-incorrect");
                button.setDisable(true);
                button.setSelected(option.getId() == submitted.getId());
            }
            options.getChildren().add(button);
        }
        cardContainer.getChildren().add(options);

        if (submitted == null) {
            continueButton.setText("Check Answer");
            continueButton.setDisable(true);
            answerGroup.selectedToggleProperty().addListener((observable, oldValue, selected) ->
                    continueButton.setDisable(selected == null));
        } else {
            Label feedback = label(submitted.isCorrect() ? "Correct!" : "Not quite.", submitted.isCorrect() ? "learning-correct" : "learning-incorrect");
            cardContainer.getChildren().add(feedback);
            if (!submitted.isCorrect()) {
                current.getOptions().stream().filter(PracticeOption::isCorrect).findFirst().ifPresent(correct ->
                        cardContainer.getChildren().add(label("Correct answer: " + correct.getOptionText(), "learning-heading")));
            }
            if (current.content() instanceof ListeningContent listening) {
                reveal("Transcript", listening.transcript());
                reveal("Translation", listening.translation());
            }
            String explanation = current.getPracticeQuestion().getExplanation();
            if (explanation != null && !explanation.isBlank()) cardContainer.getChildren().add(label(explanation, "muted-text"));
        }
    }

    @FXML private void handleContinue() {
        if(libraryMode) {handleExit();return;}
        if (service.isFinished()) {
            handleExit();
            return;
        }
        try {
            if (!service.getCurrentCard().isPractice()) service.confirmLearning();
            else if (service.getCurrentAnswer() != null) service.nextPractice();
            else {
                if (answerGroup.getSelectedToggle() == null) return;
                service.submitAnswer((long) answerGroup.getSelectedToggle().getUserData());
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

    @FXML private void handleBack() {
        service.back();
        renderCard();
    }

    @FXML private void handleExit() {
        stopAudio();
        if(dailyMode) shell.openStudyboard();
        else if(libraryMode) shell.openLibrary();
        else if (service.isPracticeBatch()) shell.openPractice();
        else shell.openRoadmap();
    }

    public void stopAudio() {
        if (speech != null) {
            speech.destroy();
            speech = null;
        }
        if (player != null) {
            player.dispose();
            player = null;
        }
    }

    private void playAudio(String path) {
        stopAudio();
        try {
            URL resource = getClass().getResource(path.startsWith("/") ? path : "/" + path);
            if (resource == null) {
                errorLabel.setText("Pronunciation audio is unavailable.");
                return;
            }
            player = new MediaPlayer(new Media(resource.toExternalForm()));
            player.setOnError(() -> errorLabel.setText("Unable to play pronunciation audio."));
            player.play();
        } catch (RuntimeException e) {
            errorLabel.setText("Unable to play pronunciation audio.");
        }
    }

    private Label label(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }
}
