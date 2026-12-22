package com.tofudev.nori.controller.admin;

import com.tofudev.nori.dao.CurriculumDAO;
import com.tofudev.nori.dao.CurriculumDAO.*;
import com.tofudev.nori.service.LessonImport;
import com.tofudev.nori.service.N5Vocabulary;
import com.tofudev.nori.service.N5Assessment;
import com.tofudev.nori.service.N5Grammar;
import com.tofudev.nori.service.N5Kanji;
import com.tofudev.nori.service.N5Reading;
import com.tofudev.nori.service.N5Listening;
import com.tofudev.nori.util.NavigationUtil;
import javafx.fxml.FXML;
import com.tofudev.nori.util.VoicePlayer;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;
import java.util.*;

public class CurriculumController {
    private final CurriculumDAO dao = new CurriculumDAO();
    @FXML
    private ComboBox<Slot> slots;
    @FXML
    private ComboBox<Revision> versions;
    @FXML
    private ComboBox<Entry> entries;
    @FXML
    private TextField title;
    @FXML
    private TextArea source, preview;
    @FXML
    private CheckBox enabled;
    @FXML
    private Label message, summary;
    @FXML
    private VBox editor;
    @FXML
    private Button publish, save, loadFile, add, loadBank;
    private final VoicePlayer speaker = new VoicePlayer();
    @FXML
    private TitledPane releasePane;
    @FXML
    private Label speakerStatus;

    // Play a known lesson recording so sound output can be checked.
    @FXML
    private void testSpeaker() {
        var sample = N5Listening.lesson(19).getLast();
        speaker.recording(sample.audio(), speakerStatus);
        if (speakerStatus.getText().isEmpty())
            speakerStatus.setText("Listen for “" + sample.japanese() + "”");
    }

    // Stop the test recording and clear its status.
    @FXML
    private void stopSpeaker() {
        speaker.stop();
        speakerStatus.setText("");
    }

    @FXML
    private Button checkRelease;
    @FXML
    private Label releaseStatus;
    @FXML
    private TextArea findings;
    private Slot current;
    private Detail detail;
    private Entry editing;
    private String baseline;
    private boolean loading;

    // Run the read-only curriculum scan in a background task and display findings.
    @FXML
    private void runReleaseChecks() {
        checkRelease.setDisable(true);
        findings.clear();
        findings.setVisible(false);
        findings.setManaged(false);
        releaseStatus.setText("Checking saved courses and local media…");
        var task = new Task<ReleaseReport>() {
            // Run the administrator-authorized release check off the JavaFX thread.
            @Override
            protected ReleaseReport call() throws SQLException {
                return dao.checkRelease();
            }
        };
        task.setOnSucceeded(event -> {
            var report = task.getValue();
            boolean issues = !report.problems().isEmpty();
            String outcome = issues ? report.problems().size() + " issues to review" : "Structural checks passed";
            String time = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            releaseStatus.setText(outcome + " at " + time + "\n" + report.summary());
            findings.setText(String.join("\n", report.problems()));
            findings.setManaged(issues);
            findings.setVisible(issues);
            checkRelease.setDisable(false);
        });
        task.setOnFailed(event -> {
            task.getException().printStackTrace();
            releaseStatus.setText(
                    "Checks incomplete. Verify administrator access, database connection and course resources.");
            checkRelease.setDisable(false);
        });
        // Keep the JavaFX interface responsive while queries and resource checks run.
        Thread.ofPlatform().daemon().name("course-release-check").start(task);
    }

    // Determine whether the current editor is the question bank.
    private boolean bank() {
        return entries != null;
    }

    private interface Action {
        // Execute the action and keep failures within the current screen.
        void run() throws SQLException, IOException;
    }

    // Execute the action and keep failures within the current screen.
    private void run(Action action) {
        message.setText("");
        try {
            action.run();
        } catch (SQLException e) {
            e.printStackTrace();
            message.setText("Database operation failed. Check the connection and scripts 11–16.");
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            message.setText(e.getMessage());
        }
    }

    // Ask the user to confirm the requested change.
    private boolean confirm(String text) {
        return NavigationUtil.alert(Alert.AlertType.CONFIRMATION, text, ButtonType.OK, ButtonType.CANCEL).showAndWait()
                .orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    // Capture the current editor values for unsaved-change detection.
    private String state() {
        return (bank() ? enabled.isSelected() : title.getText()) + "\n" + source.getText();
    }

    // Check whether navigation may proceed without losing edits.
    boolean canLeave() {
        return baseline == null || baseline.equals(state()) || confirm("Discard unsaved edits?");
    }

    // Initialize controls and load the data required for this screen.
    @FXML
    private void initialize() {
        if (releasePane != null) {
            releasePane.expandedProperty().addListener((obs, wasOpen, open) -> {
                if (!open)
                    stopSpeaker();
            });
            releasePane.sceneProperty().addListener((obs, previous, next) -> {
                if (next == null)
                    stopSpeaker();
            });
        }
        editor.setDisable(true);
        source.textProperty().addListener((o, a, b) -> preview.clear());
        slots.valueProperty().addListener((o, old, next) -> {
            if (loading || next == null)
                return;
            run(() -> {
                if (canLeave())
                    open(next);
            });
            if (current != next) {
                loading = true;
                slots.setValue(current);
                loading = false;
            }
        });
        run(() -> {
            slots.getItems().setAll(dao.slots());
            if (!slots.getItems().isEmpty())
                slots.setValue(slots.getItems().stream().filter(s -> !s.published()).findFirst()
                        .orElse(slots.getItems().getFirst()));
        });
    }

    // Load the selected lesson's saved revisions, publication state and bank.
    private void open(Slot slot) throws SQLException {
        Detail data = dao.detail(slot.id());
        current = slot;
        detail = data;
        summary.setText(data.valid() + " / 30 valid questions required   ·   " + data.bank().size() + " total   ·   "
                + data.revisions().size() + " saved revisions");
        editor.setDisable(false);
        if (bank()) {
            entries.setValue(null);
            entries.getItems().setAll(data.bank());
            fill(null);
            loadBank.setDisable(slot.n5Lesson() <= 0);
            if (slot.n5Lesson() > 0 && data.bank().isEmpty())
                loadBank();
        } else {
            versions.setValue(null);
            versions.getItems().setAll(data.revisions());
            versions.getSelectionModel().selectFirst();
            fillRevision(versions.getValue());
            boolean locked = slot.published() || !data.outline().isBlank();
            title.setEditable(!locked);
            source.setEditable(!locked);
            save.setDisable(locked);
            loadFile.setDisable(locked);
            add.setDisable(locked);
            publish.setDisable(locked || data.latest() == 0 || data.valid() < 30);
            if (!locked && data.latest() == 0) {
                preview.clear();
                if (slot.n5Lesson() > 0) {
                    source.setText(N5Vocabulary.draft(slot.n5Lesson()) + N5Grammar.draft(slot.n5Lesson())
                            + N5Kanji.draft(slot.n5Lesson()) + N5Reading.draft(slot.n5Lesson())
                            + N5Listening.draft(slot.n5Lesson()));
                    baseline = state();
                    message.setText(
                            "N5 vocabulary, grammar, kanji, reading and listening loaded. Review and save a draft to keep edits.");
                }
            }
            if (locked) {
                preview.setText(data.outline());
                message.setText("Existing lesson content is read-only to preserve student progress.");
            }
        }
    }

    // Populate the editor from the selected saved revision.
    private void fillRevision(Revision revision) {
        title.setText(revision == null ? current.title() : revision.title());
        source.setText(revision == null ? "" : revision.source());
        if (current.published() || revision == null || revision.id() == detail.latest())
            baseline = state();
        else
            baseline = null;
        if (revision != null && !current.published())
            showPreview();
    }

    // Load a selected earlier revision as editable text.
    @FXML
    private void restore() {
        if (versions.getValue() != null && canLeave()) {
            fillRevision(versions.getValue());
            if (!current.published() && versions.getValue().id() != detail.latest()) {
                baseline = "";
                message.setText("Viewing an older revision. Save to make it the latest draft.");
            }
        }
    }

    // Populate the question editor with the selected bank row.
    private void fill(Entry row) {
        editing = row;
        add.setDisable(row != null);
        source.setText(row == null ? "" : row.question().line());
        enabled.setSelected(row == null || row.enabled());
        save.setText(row == null ? "Add questions" : "Update #" + row.id());
        preview.setText(row == null ? "" : row.question().preview());
        baseline = state();
    }

    // Load bundled questions whose prompts are not already saved.
    @FXML
    private void loadBank() {
        run(() -> {
            if (!canLeave())
                return;
            var saved = new HashSet<String>();
            for (var entry : detail.bank())
                saved.add(entry.question().prompt().strip());
            var rows = new StringBuilder();
            for (var q : N5Assessment.lesson(current.n5Lesson())) {
                if (!saved.contains(q.prompt()))
                    rows.append(q.line()).append('\n');
            }
            if (rows.isEmpty()) {
                message.setText("All bundled questions are already saved, including any disabled ones.");
                return;
            }
            entries.setValue(null);
            fill(null);
            source.setText(rows.toString());
            showPreview();
            baseline = state();
            message.setText(message.getText() + " ready for review. Choose Add questions to save them.");
        });
    }

    // Open the selected bank entry for editing.
    @FXML
    private void edit() {
        if (entries.getValue() != null && canLeave())
            fill(entries.getValue());
    }

    // Prepare a blank question editor after checking unsaved changes.
    @FXML
    private void fresh() {
        if (canLeave()) {
            entries.setValue(null);
            fill(null);
        }
    }

    // Open a form for adding a correctly structured import row.
    @FXML
    private void addRow() {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(source.getScene().getWindow());
        dialog.setTitle(bank() ? "New assessment question" : "New study and practice pair");
        var pane = dialog.getDialogPane();
        pane.getStylesheets().add(getClass().getResource("/css/main.css").toExternalForm());
        pane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        var grid = new GridPane();
        grid.setVgap(7);
        grid.setHgap(12);
        grid.getStyleClass().add("studyboard-card");
        var type = new ComboBox<String>();
        var labels = new Label[] { new Label(), new Label(), new Label() };
        List<TextField> inputs = new ArrayList<>();
        if (!bank()) {
            grid.addRow(0, new Label("Study type"), type);
            type.getItems().addAll("VOCABULARY", "GRAMMAR", "KANJI", "KANA", "READING", "LISTENING");
            type.valueProperty().addListener((observable, previous, value) -> {
                String[] names = switch (type.getValue()) {
                case "VOCABULARY" -> new String[] { "Word", "Reading", "Meaning" };
                case "GRAMMAR" -> new String[] { "Pattern", "Meaning", "Formation" };
                case "KANJI" -> new String[] { "Character", "Meanings", "On reading" };
                case "KANA" -> new String[] { "Character", "Reading", "Example word" };
                case "READING" -> new String[] { "Passage", "Translation", "Reading support" };
                default -> new String[] { "Audio path or tts:ja-JP", "Transcript", "Translation" };
                };
                for (int i = 0; i < 3; i++)
                    labels[i].setText(names[i]);
            });
            type.getSelectionModel().selectFirst();
            for (var label : List.of(new Label("Section"), labels[0], labels[1], labels[2])) {
                var field = new TextField();
                inputs.add(field);
                grid.addRow(inputs.size(), label, field);
            }
        }
        for (String name : List.of("Prompt", "Choice 1", "Choice 2", "Choice 3", "Choice 4", "Answer (1–4)",
                "Explanation")) {
            var field = new TextField();
            field.setPrefColumnCount(26);
            inputs.add(field);
            grid.addRow(inputs.size(), new Label(name), field);
        }
        var kun = new TextField();
        if (!bank()) {
            var kunLabel = new Label("Kun reading");
            kun.visibleProperty().bind(type.valueProperty().isEqualTo("KANJI"));
            kunLabel.visibleProperty().bind(kun.visibleProperty());
            kunLabel.managedProperty().bind(kun.visibleProperty());
            kun.managedProperty().bind(kun.visibleProperty());
            grid.addRow(inputs.size() + 1, kunLabel, kun);
        }
        Label error = new Label();
        error.setWrapText(true);
        error.setMaxWidth(380);
        grid.add(error, 0, inputs.size() + 2, 2, 1);
        pane.setContent(new ScrollPane(grid));
        pane.setPrefHeight(Math.min(590, source.getScene().getHeight() * 0.85));
        pane.lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            try {
                var fields = inputs.stream().map(TextField::getText).toList();
                if (fields.stream().anyMatch(v -> v.contains("|")))
                    throw new IllegalArgumentException("Use text without vertical bars.");
                String row = (bank() ? "" : type.getValue() + "|") + String.join("|", fields);
                if (!bank() && "KANJI".equals(type.getValue()) && !kun.getText().isBlank()) {
                    if (kun.getText().contains("|"))
                        throw new IllegalArgumentException("Use text without vertical bars.");
                    row += "|" + kun.getText().strip();
                }
                String combined = source.getText().stripTrailing() + "\n" + row;
                LessonImport.parse(combined.strip(), bank());
                if (row.stripLeading().startsWith("#"))
                    throw new IllegalArgumentException("A row starting with # is a comment.");
                source.setText(combined.strip());
                showPreview();
            } catch (IllegalArgumentException ex) {
                error.setText(ex.getMessage());
                e.consume();
            }
        });
        dialog.showAndWait();
    }

    // Read the selected import file into the editor.
    @FXML
    private void load() {
        if (!source.isEditable())
            return;
        run(() -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Open UTF-8 lesson or question rows");
            var file = chooser.showOpenDialog(source.getScene().getWindow());
            if (file == null)
                return;
            if (file.length() > 2_000_000)
                throw new IllegalArgumentException("Choose a file under 2 MB.");
            String text = Files.readString(file.toPath());
            LessonImport.parse(text, bank());
            if (!source.getText().isBlank() && !confirm("Replace the editor contents with this file?"))
                return;
            if (bank()) {
                entries.setValue(null);
                fill(null);
            }
            source.setText(text);
            showPreview();
        });
    }

    // Validate editor rows and display questions, keys and support before saving.
    private void showPreview() {
        var parsed = LessonImport.parse(source.getText(), bank());
        StringBuilder review = new StringBuilder(parsed.preview());
        if (!bank() && !detail.bank().isEmpty()) {
            review.append("Assessment bank • enabled questions\n\n");
            for (var row : detail.bank())
                if (row.enabled())
                    review.append(row.question().preview()).append("\n\n");
        }
        preview.setText(review.toString());
        message.setText(bank() ? parsed.bank().size() + " valid questions"
                : parsed.pairs().size() + " study and practice pairs");
    }

    // Validate and preview the current editor contents.
    @FXML
    private void previewRows() {
        run(this::showPreview);
    }

    // Save a draft revision or update the question bank after validation.
    @FXML
    private void saveRows() {
        run(() -> {
            showPreview();
            if (bank()) {
                if (!confirm("Save " + (editing == null ? "new questions" : "question #" + editing.id()) + " for "
                        + current + "? Existing attempts keep their original answers."))
                    return;
                dao.changeBank(current.id(), editing, source.getText(), enabled.isSelected());
            } else {
                dao.save(current.id(), detail.latest(), title.getText(), source.getText());
            }
            open(current);
            message.setText(bank() ? "Question bank saved."
                    : "Draft saved. Review the lesson and question bank before publishing.");
        });
    }

    // Confirm publication of the reviewed lesson and enabled assessment bank.
    @FXML
    private void publish() {
        run(() -> {
            var latest = detail.revisions().getFirst();
            if (!source.getText().equals(latest.source()) || !title.getText().equals(latest.title()))
                throw new IllegalArgumentException("Save your changes before publishing.");
            showPreview();
            if (!confirm("I reviewed the study material, practice and assessment questions. Publish “" + latest.title()
                    + "” to students and lock this lesson?"))
                return;
            dao.publish(current.id(), detail.latest(), detail.bank());
            baseline = null;
            long id = current.id();
            var refreshed = dao.slots();
            slots.getItems().setAll(refreshed);
            slots.setValue(refreshed.stream().filter(s -> s.id() == id).findFirst().orElseThrow());
            message.setText("Lesson published.");
        });
    }
}
