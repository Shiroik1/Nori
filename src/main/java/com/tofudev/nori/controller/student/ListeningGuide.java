package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.VoicePlayer;
import com.tofudev.nori.service.N5Kaiwa;
import com.tofudev.nori.service.N5Listening;
import com.tofudev.nori.service.N5Mondai;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.util.ArrayList;

final class ListeningGuide {
    private final int number;
    private final VoicePlayer voice;
    private final VBox body = new VBox(12);

    private boolean navigating;
    private final ComboBox<String> sections = new ComboBox<>();
    private final ArrayList<Integer> starts = new ArrayList<>();

    // Create the section view with its content.
    private void section(String name, int index) {
        sections.getItems().add(name);
        starts.add(index);
    }

    // Initialize listening guide with the supplied values.
    private ListeningGuide(int number, VoicePlayer voice) {
        this.number = number;
        this.voice = voice;
        section("Kaiwa", -1);
        section("1  ·  Short questions", 0);
        int index = N5Listening.lesson(number).size();
        for (var drill : N5Mondai.lesson(number)) {
            if (drill.item() == 1)
                section(drill.track() + "  ·  " + drill.title(), index);
            index++;
        }
        sections.setOnAction(e -> {
            int selected = sections.getSelectionModel().getSelectedIndex();
            if (!navigating && selected >= 0)
                show(starts.get(selected));
        });
        body.getStyleClass().add("studyboard-card");
    }

    // Build an expandable guide for the requested chapter.
    static TitledPane pane(int number, VoicePlayer voice) {
        var prompts = N5Listening.lesson(number);
        var pane = new TitledPane(
                "Listening  ·  Kaiwa + " + (prompts.size() + N5Mondai.lesson(number).size()) + " questions", null);
        pane.setExpanded(false);
        pane.setAnimated(false);
        pane.expandedProperty().addListener((obs, wasOpen, open) -> {
            if (!open)
                voice.stop();
            else if (pane.getContent() == null) {
                var guide = new ListeningGuide(number, voice);
                guide.show(-1);
                pane.setContent(new VBox(8, guide.sections, guide.body));
            }
        });
        return pane;
    }

    // The conversation comes before the numbered Mondai prompts.
    private void show(int index) {
        voice.stop();
        var prompts = N5Listening.lesson(number);
        var dialogue = N5Kaiwa.lesson(number);
        boolean kaiwa = index == -1;
        var drills = N5Mondai.lesson(number);
        var drill = index < prompts.size() ? null : drills.get(index - prompts.size());
        int section = starts.size() - 1;
        while (starts.get(section) > index)
            section--;
        navigating = true;
        sections.getSelectionModel().select(section);
        navigating = false;
        var item = kaiwa || drill != null ? null : prompts.get(index);
        String path = drill != null ? drill.question().audio() : kaiwa ? dialogue.audio() : item.audio();
        var question = drill != null ? drill.question()
                : kaiwa ? dialogue.check() : N5Listening.question(number, index);
        var play = new Button("Play / Replay");
        play.getStyleClass().add("primary-button");
        var status = ReadingGuide.text("", "muted-text");
        status.managedProperty().bind(status.textProperty().isNotEmpty());
        play.setOnAction(e -> voice.recording(path, status));
        var stop = new Button("Stop");
        stop.getStyleClass().add("secondary-button");
        stop.setOnAction(e -> voice.stop());
        var previous = new Button(index == 0 ? "Kaiwa" : "Previous");
        var next = new Button(kaiwa ? "Questions" : "Next");
        previous.getStyleClass().add("secondary-button");
        next.getStyleClass().add("secondary-button");
        previous.setDisable(kaiwa);
        next.setDisable(index + 1 == prompts.size() + drills.size());
        previous.setOnAction(e -> show(index - 1));
        next.setOnAction(e -> show(index + 1));
        body.getChildren().setAll(new HBox(8, previous, play, stop, next), status);
        if (drill != null) {
            int count = (section + 1 < starts.size() ? starts.get(section + 1) : prompts.size() + drills.size())
                    - starts.get(section);
            body.getChildren().add(ReadingGuide.text(
                    "Mondai " + drill.track() + "  ·  Question " + drill.item() + " of " + count, "learning-heading"));
            if (!drill.image().isEmpty()) {
                var pictures = new ImageView(getClass().getResource(drill.image()).toExternalForm());
                pictures.setPreserveRatio(true);
                pictures.fitWidthProperty()
                        .bind(javafx.beans.binding.Bindings.min(720, body.widthProperty().subtract(48)));
                body.getChildren().add(pictures);
            }
            body.getChildren().add(ReadingGuide.quiz(question, question.prompt(), question.explanation()));
            return;
        }
        String japanese = kaiwa ? dialogue.transcript() : item.japanese();
        String english = kaiwa ? dialogue.translation() : item.english();
        var transcript = new TitledPane("Transcript", RubyText.passage(japanese, "learning-passage"));
        transcript.setExpanded(false);
        String heading = kaiwa ? "Kaiwa  ·  " + dialogue.title()
                : "Mondai  ·  CD " + item.track() + "  ·  Question " + (index + 1) + " of " + prompts.size();
        body.getChildren().addAll(RubyText.passage(heading, "learning-heading"),
                ReadingGuide.text(kaiwa ? "Listen to the conversation and answer the question."
                        : "Try answering aloud, then check the meaning.", "muted-text"),
                ReadingGuide.quiz(question, kaiwa ? question.prompt() : "Choose the meaning",
                        kaiwa ? question.explanation() : english),
                transcript, ReadingGuide.reveal("English translation", english));
        if (!kaiwa) {
            var sample = new TitledPane("Sample reply", RubyText.passage(item.sample(), "learning-passage"));
            sample.setExpanded(false);
            body.getChildren().add(sample);
        }
    }
}
