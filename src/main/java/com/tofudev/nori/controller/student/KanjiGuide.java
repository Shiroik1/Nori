package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.FlashcardService;
import com.tofudev.nori.service.FlashcardService.Draft;
import com.tofudev.nori.service.N5Kanji;
import com.tofudev.nori.service.N5Kanji.Entry;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

final class KanjiGuide {
    // Prevent direct construction of this utility class.
    private KanjiGuide() {
    }

    // Build an expandable guide for the requested chapter.
    static TitledPane pane(int lesson) {
        var entries = N5Kanji.lesson(lesson);
        var pane = new TitledPane("Kanji  ·  " + entries.size() + " characters", null);
        pane.setExpanded(false);
        pane.setAnimated(false);
        pane.expandedProperty().addListener((obs, before, open) -> {
            if (!open || pane.getContent() != null)
                return;
            var guide = text(
                    "Kun’yomi is the native Japanese reading, shown in hiragana. On’yomi is the Chinese-derived reading, shown in katakana. Compounds often use on’yomi, but learn the whole word to be sure. A dot separates the kana ending, as in 食べる (た.べる). A dash means no common reading is listed here.",
                    "muted-text");
            var buttons = new FlowPane(8, 8);
            var body = new VBox(8);
            var decks = new DeckPicker();
            for (var entry : entries) {
                var button = new Button(entry.character());
                button.setAccessibleText(entry.character() + " " + entry.meaning());
                button.setOnAction(e -> {
                    for (var node : buttons.getChildren()) {
                        node.getStyleClass().removeAll("primary-button", "secondary-button");
                        node.getStyleClass().add(node == button ? "primary-button" : "secondary-button");
                    }
                    show(entry, body, decks);
                });
                buttons.getChildren().add(button);
            }
            ((Button) buttons.getChildren().getFirst()).fire();
            pane.setContent(new VBox(12, guide, buttons, body));
        });
        return pane;
    }

    // Construct or normalize text for display or validation.
    private static Label text(String value, String style) {
        var label = new Label(value);
        label.setWrapText(true);
        label.getStyleClass().add(style);
        return label;
    }

    // Display the supplied item or view.
    private static void show(Entry entry, VBox body, DeckPicker decks) {
        var base = entry.words().getFirst();
        var header = new HBox(20, text(entry.character(), "kana-character"),
                new VBox(6, text(entry.meaning(), "learning-heading"), text(entry.readings(), "stat-caption")));
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().addAll("studyboard-card", "mint-panel");
        var kanji = FlashcardService.kanjiDraft(entry.character(), entry.meaning(), entry.kun(), entry.on(),
                base.word() + " (" + base.reading() + ") — " + base.meaning());
        body.getChildren().setAll(header, decks.picker("Save kanji", kanji), text("Base word", "learning-heading"));
        int index = 0;
        for (var word : entry.words()) {
            if (index++ == 1)
                body.getChildren().add(text("Connected words", "learning-heading"));
            var description = new VBox(4, RubyText.word(word.word(), word.reading(), "learning-heading"),
                    text(word.meaning(), "muted-text"));
            description.setMinWidth(0);
            HBox.setHgrow(description, Priority.ALWAYS);
            var draft = new Draft("Vocabulary", word.word(), word.reading() + "\n" + word.meaning());
            var row = new HBox(10, description, decks.picker("Save word", draft));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("section-row");
            body.getChildren().add(row);
        }
    }
}
