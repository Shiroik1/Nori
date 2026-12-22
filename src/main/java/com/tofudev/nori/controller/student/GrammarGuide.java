package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.N5Grammar;
import com.tofudev.nori.service.N5Grammar.Lesson;
import javafx.beans.binding.Bindings;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Objects;

final class GrammarGuide {
    // Prevent direct construction of this utility class.
    private GrammarGuide() {
    }

    // Build an expandable guide for the requested chapter.
    static TitledPane pane(int number) {
        var lesson = N5Grammar.lesson(number);
        var pane = new TitledPane("Grammar  ·  " + lesson.title(), null);
        pane.setAnimated(false);
        pane.setExpanded(false);
        pane.expandedProperty().addListener((obs, old, open) -> {
            // Release full-size pages when a student closes this guide.
            pane.setContent(open ? guide(lesson) : null);
        });
        return pane;
    }

    // Build the detailed grammar study guide.
    private static VBox guide(Lesson lesson) {
        var tabs = new FlowPane(8, 8);
        var group = new ToggleGroup();
        var body = new VBox(10);
        for (String name : List.of("Patterns", "Book examples", "Practice A", "Verb forms")) {
            var button = new ToggleButton(name);
            button.setToggleGroup(group);
            tabs.getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((obs, previous, selected) -> {
            if (selected == null) {
                group.selectToggle(previous);
                return;
            }
            for (var item : group.getToggles()) {
                var button = (ToggleButton) item;
                button.getStyleClass().removeAll("primary-button", "secondary-button");
                button.getStyleClass().add(item == selected ? "primary-button" : "secondary-button");
            }
            body.getChildren().setAll(switch (group.getToggles().indexOf(selected)) {
            case 0 -> patterns(lesson);
            case 1 -> examples(lesson);
            case 2 -> new VBox(10, text(
                    "Read across each row. Choose one item from each column, then swap a word and say the new sentence. The shaded items show what changes."),
                    page(lesson.page() + 2, "Practice A"));
            default -> verbs();
            });
        });
        group.selectToggle(group.getToggles().getFirst());
        return new VBox(12, tabs, body);
    }

    // Construct or normalize text for display or validation.
    private static javafx.scene.Node text(String value, String... styles) {
        if (value.codePoints().anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN))
            return RubyText.passage(value, styles);
        var label = new Label(value);
        label.setMinWidth(0);
        label.setWrapText(true);
        label.getStyleClass().addAll(styles);
        return label;
    }

    // Display grammar patterns with their explanations and examples.
    private static VBox patterns(Lesson lesson) {
        var content = new VBox(10, text(
                "N means noun, V means verb. Replace the labels with words. A slash shows alternatives, brackets show optional words and ～ stands for the rest of the phrase. Read Japanese from left to right. Particles like は and を come after the words they mark.",
                "muted-text"));
        int i = 0;
        for (var p : lesson.patterns()) {
            var card = new VBox(6, text(++i + "   " + p.purpose(), "learning-heading"), text(p.form(), "course-title"),
                    text(p.explanation()), text(p.japanese(), "learning-heading"), text(p.english()));
            card.getStyleClass().addAll("studyboard-card", i % 2 == 1 ? "mint-panel" : "lavender-panel");
            content.getChildren().add(card);
        }
        return content;
    }

    // Display the associated example sentences.
    private static VBox examples(Lesson lesson) {
        var translations = new VBox(10);
        numbered(translations, "文型  ·  Model sentences", lesson.models());
        numbered(translations, "例文  ·  Examples", lesson.examples());
        var scan = page(lesson.page(), "Model sentences and examples");
        translations.setPrefWidth(330);
        HBox.setHgrow(translations, Priority.ALWAYS);
        var columns = new HBox(14, scan, translations);
        // Stack on smaller windows so both the readings and translations remain legible.
        var layout = new VBox();
        layout.getChildren().add(columns);
        layout.widthProperty().addListener((obs, old, width) -> {
            boolean narrow = width.doubleValue() < 760;
            if (narrow == columns.getChildren().isEmpty())
                return;
            if (narrow) {
                columns.getChildren().clear();
                layout.getChildren().setAll(scan, translations);
            } else {
                layout.getChildren().setAll(columns);
                columns.getChildren().setAll(scan, translations);
            }
        });
        return new VBox(10, text(
                "Match each number to its English meaning. The small kana above kanji show how to read them. Brackets mark words you can leave out.",
                "muted-text"), layout);
    }

    // Display the supplied examples in their original order.
    private static void numbered(VBox list, String title, List<String> lines) {
        list.getChildren().add(text(title, "learning-heading"));
        for (int i = 0; i < lines.size(); i++)
            list.getChildren().add(text((i + 1) + ".  " + lines.get(i)));
    }

    // Build the reference page for the selected topic.
    private static VBox page(int number, String description) {
        String url = Objects.requireNonNull(GrammarGuide.class.getResource("/content/n5-grammar/" + number + ".jpg"))
                .toExternalForm();
        var image = new ImageView(url);
        image.setPreserveRatio(true);
        image.setAccessibleText(description);
        var zoom = new Button("Enlarge page");
        zoom.getStyleClass().add("secondary-button");
        zoom.setOnAction(e -> {
            var dialog = new Dialog<Void>();
            dialog.initOwner(zoom.getScene().getWindow());
            dialog.setTitle(description);
            dialog.setResizable(true);
            var scroll = new ScrollPane(new ImageView(image.getImage()));
            scroll.setPannable(true);
            scroll.setPrefViewportWidth(Math.min(1050, zoom.getScene().getWidth() * .85));
            scroll.setPrefViewportHeight(zoom.getScene().getHeight() * .75);
            dialog.getDialogPane().setContent(scroll);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();
        });
        var box = new VBox(6, zoom, image);
        box.setMinWidth(0);
        box.setPrefWidth(530);
        box.setMaxWidth(680);
        image.fitWidthProperty().bind(Bindings.max(1, box.widthProperty()));
        return box;
    }

    // Display verb groups and conjugation information.
    private static VBox verbs() {
        var detail = new VBox(10, text("How to read a verb", "learning-heading"), text(
                "A verb tells you what happens. Its ending changes for tense, politeness and meaning. The same form works for I, you and they. Learn 書く (かく, write) together with 書きます (かきます). The part before ます is the stem, 書き."),
                text("Which group is it?", "learning-heading"),
                text("Start with the dictionary form. The group tells you which part of a verb changes. Learn each new verb with its group and its polite ます form."),
                text("I  ·  Godan", "learning-heading"),
                text("If the dictionary form ends in う, く, ぐ, す, つ, ぬ, ぶ or む, it belongs here. So do verbs ending in -aru, -uru or -oru, except する and 来る and their compounds. The final kana changes row. For the ます stem move the final u sound to i (書く → 書きます, 待つ → 待ちます). For ない move to a (書かない, 待たない). Use わ for う (買わない). ある becomes ない."),
                text("II  ·  Ichidan", "learning-heading"),
                text("These end in an i or e sound plus る. Drop る and add ます, ない, て or た. 見る → 見ます, 見ない, 見て, 見た. Some similar verbs belong to Group I, including 帰る (かえる), 入る (はいる), 走る (はしる) and 切る (きる)."),
                text("III  ·  Irregular", "learning-heading"),
                text("する → します, しない, して, した. The same applies to 勉強する. 来る (くる) → きます, こない, きて, きた. Memorize the changing reading."),
                text("Group I  ·  て and た sound changes", "learning-heading"),
                text("う・つ・る → って／った     買う → 買って → 買った\nむ・ぶ・ぬ → んで／んだ     読む → 読んで → 読んだ\nく → いて／いた     書く → 書いて → 書いた\nぐ → いで／いだ     急ぐ → 急いで → 急いだ\nす → して／した     話す → 話して → 話した\nException     行く → 行って → 行った"),
                text("Polite and plain forms", "learning-heading"),
                text("Habit or future     書きます → 書く\nNegative     書きません → 書かない\nPast     書きました → 書いた\nPast negative     書きませんでした → 書かなかった"),
                text("Read the chart from left to right. Compare polite ます (Lesson 13), dictionary (18), negative ない (17), past た (19) and connecting て (14). The lower table shows the four plain forms from Lesson 20."),
                page(252, "Verb forms"));
        detail.getStyleClass().addAll("studyboard-card", "mint-panel");
        return detail;
    }
}
