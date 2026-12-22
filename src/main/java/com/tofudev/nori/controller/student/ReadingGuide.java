package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.N5Reading;
import com.tofudev.nori.service.LessonImport;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

final class ReadingGuide {
    // Prevent direct construction of this utility class.
    private ReadingGuide() {
    }

    // Build an expandable guide for the requested chapter.
    static TitledPane pane(int number) {
        var readings = N5Reading.lesson(number);
        var pane = new TitledPane("Reading  ·  " + readings.size() + " passages", null);
        pane.setExpanded(false);
        pane.setAnimated(false);
        pane.expandedProperty().addListener((obs, old, open) -> {
            if (!open || pane.getContent() != null)
                return;
            var list = new VBox(8);
            int index = 0;
            for (var reading : readings) {
                var item = new TitledPane(++index + "   " + reading.title() + "   ·   " + reading.source(), null);
                item.setExpanded(false);
                item.setAnimated(false);
                item.expandedProperty().addListener((o, wasOpen, expanded) -> {
                    if (expanded && item.getContent() == null)
                        item.setContent(content(reading));
                });
                list.getChildren().add(item);
            }
            pane.setContent(list);
        });
        return pane;
    }

    // Construct or normalize text for display or validation.
    static Label text(String value, String style) {
        var label = new Label(value);
        label.setWrapText(true);
        label.setMinWidth(0);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add(style);
        return label;
    }

    // Create or reveal optional study support.
    static TitledPane reveal(String title, String value) {
        var pane = new TitledPane(title, text(value, "learning-passage"));
        pane.setExpanded(false);
        return pane;
    }

    // Build the study content and its interactive question.
    private static VBox content(N5Reading.Reading reading) {
        var passage = RubyText.passage(reading.passage(), "learning-passage");
        var question = reading.question();
        var quiz = quiz(question, question.prompt(), question.explanation());
        var body = new VBox(12, passage, reveal("Reading help", reading.support().replace("、", "\n")), quiz,
                reveal("English translation", reading.translation()));
        body.getStyleClass().add("studyboard-card");
        return body;
    }

    // Build an interactive question with choices and answer feedback.
    static VBox quiz(LessonImport.Question question, String title, String explanation) {
        var quiz = new VBox(10, text(title, "learning-heading"));
        quiz.getStyleClass().addAll("studyboard-card", "mint-panel");
        var choices = new ToggleGroup();
        for (var option : question.choices()) {
            var button = new RadioButton(option);
            button.setWrapText(true);
            button.setToggleGroup(choices);
            quiz.getChildren().add(button);
        }
        var check = new Button("Check answer");
        check.getStyleClass().add("primary-button");
        check.disableProperty().bind(choices.selectedToggleProperty().isNull());
        var feedback = text("", "learning-passage");
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());
        choices.selectedToggleProperty().addListener((o, previous, selected) -> feedback.setText(""));
        check.setOnAction(event -> {
            int selected = choices.getToggles().indexOf(choices.getSelectedToggle()) + 1;
            feedback.setText(selected == question.key() ? "Correct. " + explanation : "Try again. " + explanation);
        });
        quiz.getChildren().addAll(check, feedback);
        return quiz;
    }
}
