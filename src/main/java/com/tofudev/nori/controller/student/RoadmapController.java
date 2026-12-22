package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.VoicePlayer;
import com.tofudev.nori.service.StudentProgressService;
import com.tofudev.nori.service.StudentProgressService.*;
import javafx.fxml.FXML;
import com.tofudev.nori.service.N5Vocabulary;
import com.tofudev.nori.service.FlashcardService;
import java.util.Locale;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;

public class RoadmapController {
    @FXML
    private VBox curriculumList;
    @FXML
    private Label errorLabel;
    private StudentShellController shell;
    private final VoicePlayer voice = new VoicePlayer();

    // Stop roadmap audio when the view is removed from the scene.
    @FXML
    private void initialize() {
        curriculumList.sceneProperty().addListener((obs, old, scene) -> {
            if (scene == null)
                voice.stop();
        });
    }

    // Connect the shell and display the selected course before other courses.
    public void setShell(StudentShellController shell) {
        this.shell = shell;
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        try {
            var profile = new com.tofudev.nori.service.StudyboardService().getCurrentProfile();
            var courses = new StudentProgressService().roadmap();
            for (var course : courses)
                if (java.util.Objects.equals(profile.getSelectedCourseId(), course.course().getId()))
                    showCourse(course, true);
            for (var course : courses)
                if (!java.util.Objects.equals(profile.getSelectedCourseId(), course.course().getId()))
                    showCourse(course, false);
        } catch (SQLException | IllegalStateException e) {
            curriculumList.getChildren().clear();
            errorLabel.setText("Could not load the roadmap. Check the database connection and curriculum setup.");
            errorLabel.setVisible(true);
            e.printStackTrace();
        }
    }

    // Render overall course progress and expandable lesson sections.
    private void showCourse(CourseProgress course, boolean current) {
        VBox header = new VBox(8);
        header.getStyleClass().add("studyboard-card");
        Label title = new Label(course.course().getTitle());
        title.getStyleClass().add("course-title");
        if (current) {
            var badge = new Label("YOUR COURSE");
            badge.getStyleClass().add("eyebrow");
            header.getChildren().add(badge);
            header.getStyleClass().add("today-panel");
        }
        header.getChildren().add(title);
        if (!course.course().isSelectable() || course.lessons().isEmpty()) {
            header.getChildren().add(new Label("Coming soon"));
            curriculumList.getChildren().add(header);
            return;
        }
        int completed = course.completedLessons(), total = course.lessons().size();
        Label summary = new Label(
                (course.complete() ? "Course complete · " : "") + completed + " / " + total + " lessons completed");
        ProgressBar progress = new ProgressBar((double) completed / total);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("learning-progress");
        header.getChildren().addAll(summary, progress);
        curriculumList.getChildren().add(header);
        VBox lessonRows = new VBox(8);
        boolean expanded = false;
        for (LessonProgress lesson : course.lessons()) {
            var words = "N5".equals(course.course().getCode()) ? N5Vocabulary.lesson(lesson.lesson().getLessonNumber())
                    : List.<N5Vocabulary.Word>of();
            if (lesson.assessment() == null || !lesson.lesson().isPublished()) {
                Label draft = new Label(lesson.lesson().getTitle() + "  ·  Coming soon");
                draft.getStyleClass().addAll("studyboard-card", "muted-text");
                draft.setMaxWidth(Double.MAX_VALUE);
                if (words.isEmpty())
                    lessonRows.getChildren().add(draft);
                else {
                    var chapter = new TitledPane(
                            lesson.lesson().getTitle() + "  ·  Vocabulary, grammar, kanji, reading & listening",
                            references(lesson.lesson().getLessonNumber(), words));
                    chapter.setExpanded(false);
                    lessonRows.getChildren().add(chapter);
                }
                continue;
            }
            VBox rows = new VBox(8);
            if (!words.isEmpty()) {
                var guide = new TitledPane("Study guides and listening practice",
                        references(lesson.lesson().getLessonNumber(), words));
                guide.getStyleClass().add("resource-guide");
                guide.setExpanded(false);
                guide.setAnimated(false);
                guide.expandedProperty().addListener((obs, old, open) -> {
                    if (!open)
                        voice.stop();
                });
                rows.getChildren().add(guide);
            }
            var recommended = lesson.sections().stream()
                    .filter(s -> s.section().isRequired() && !s.counts().complete() && s.counts().total() > 0)
                    .findFirst().orElse(null);
            for (var section : lesson.sections())
                rows.getChildren().add(sectionRow(section, section == recommended));
            var status = lesson.assessment();
            String description = lesson.state().label();
            if (status.best() >= 0)
                description += " · Best " + status.best() + " / 15";
            if (!status.requiredComplete() && lesson.counts().total() > 0)
                description += " · Finish required cards to unlock";
            Label info = new Label(description);
            info.setWrapText(true);
            HBox.setHgrow(info, Priority.ALWAYS);
            info.setMaxWidth(Double.MAX_VALUE);
            boolean ready = status.canStart() && !lesson.complete();
            Button test = new Button(ready ? status.openAttempt() != null ? "Resume assessment" : "Take assessment"
                    : "Assessment & history");
            test.getStyleClass().add(ready ? "primary-button" : "secondary-button");
            test.setOnAction(event -> shell.openAssessment(lesson.lesson().getId()));
            HBox testRow = new HBox(12, info, test);
            testRow.setAlignment(Pos.CENTER_LEFT);
            testRow.getStyleClass().add("section-row");
            rows.getChildren().add(testRow);
            TitledPane pane = new TitledPane(lesson.lesson().getTitle(), rows);
            pane.setWrapText(true);
            pane.setAnimated(false);
            String sectionCount = lesson.completedSections() + "/" + lesson.sections().size();
            var state = new Label(lesson.complete() ? "✓ Complete" : lesson.state().label() + "  ·  " + sectionCount);
            state.setTooltip(new Tooltip(sectionCount + " sections complete"));
            state.getStyleClass().add(lesson.complete() ? "done-state" : "lesson-state");
            pane.setGraphic(state);
            pane.setContentDisplay(ContentDisplay.RIGHT);
            pane.setGraphicTextGap(12);
            pane.expandedProperty().addListener((obs, old, open) -> {
                if (!open)
                    voice.stop();
            });
            pane.setExpanded(!expanded && !lesson.complete());
            expanded |= pane.isExpanded();
            lessonRows.getChildren().add(pane);
        }
        TitledPane coursePane = new TitledPane(
                "Lessons  ·  " + course.publishedLessons() + " of " + total + " available", lessonRows);
        coursePane.getStyleClass().add("lesson-list");
        coursePane.setAnimated(false);
        coursePane.setExpanded(current && !course.complete());
        coursePane.expandedProperty().addListener((obs, old, open) -> {
            if (!open)
                voice.stop();
        });
        curriculumList.getChildren().add(coursePane);
    }

    // Group the vocabulary, grammar, kanji, reading and listening guides.
    private VBox references(int number, List<N5Vocabulary.Word> words) {
        return new VBox(8, vocabulary("Word list", words), GrammarGuide.pane(number), KanjiGuide.pane(number),
                ReadingGuide.pane(number), ListeningGuide.pane(number, voice));
    }

    // Build a searchable word list with flashcard actions.
    private TitledPane vocabulary(String title, List<N5Vocabulary.Word> words) {
        var content = new VBox(8);
        var pane = new TitledPane("", content);
        pane.setText(title + "  ·  Vocabulary  ·  " + words.size() + " entries");
        pane.setExpanded(false);
        pane.expandedProperty().addListener((o, old, expanded) -> {
            if (!expanded || !content.getChildren().isEmpty())
                return;
            var search = new TextField();
            search.setPromptText("Search Japanese, reading or English");
            var list = new ListView<N5Vocabulary.Word>();
            list.setPrefHeight(270);
            list.setPlaceholder(new Label("No matching words"));
            list.setCellFactory(view -> new ListCell<>() {
                // Refresh the cell contents and clear recycled cells when empty.
                @Override
                protected void updateItem(N5Vocabulary.Word word, boolean empty) {
                    super.updateItem(word, empty);
                    if (empty || word == null) {
                        setGraphic(null);
                        return;
                    }
                    var term = RubyText.word(word.word(), word.reading(), "course-title");
                    var meaning = new Label(word.meaning());
                    meaning.setWrapText(true);
                    var row = new VBox(3, term);
                    if (!word.word().equals(word.reading()) && !term.hasFurigana())
                        row.getChildren().add(new Label(word.reading()));
                    row.getChildren().add(meaning);
                    row.setPrefWidth(Math.max(240, view.getWidth() - 52));
                    setGraphic(row);
                }
            });
            list.getItems().setAll(words);
            search.textProperty().addListener((obs, before, after) -> {
                String query = after.strip().toLowerCase(Locale.ROOT);
                list.getItems().setAll(words.stream().filter(w -> (w.word() + " " + w.reading() + " " + w.meaning())
                        .toLowerCase(Locale.ROOT).contains(query)).toList());
            });
            var decks = new ComboBox<String>();
            decks.setEditable(true);
            decks.setValue("Vocabulary");
            decks.setPrefWidth(210);
            var service = new FlashcardService();
            var feedback = new Label();
            feedback.setWrapText(true);
            decks.setOnShowing(e -> {
                try {
                    String selected = decks.getEditor().getText();
                    decks.getItems().setAll(service.personalDecks());
                    decks.setValue(selected);
                } catch (SQLException ex) {
                    feedback.setText("Unable to load decks.");
                }
            });
            var add = new Button("Add to deck");
            add.getStyleClass().add("primary-button");
            add.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
            add.setOnAction(e -> {
                var word = list.getSelectionModel().getSelectedItem();
                try {
                    boolean saved = service.addWord(decks.getEditor().getText(), new FlashcardService.Draft(
                            "Vocabulary", word.word(), word.reading() + "\n" + word.meaning()));
                    feedback.setText(word.word() + (saved ? " saved." : " is already in this deck."));
                } catch (SQLException ex) {
                    feedback.setText("Could not save this card.");
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    feedback.setText(ex.getMessage());
                }
            });
            content.getChildren().addAll(search, list, new FlowPane(8, 8, decks, add), feedback);
            content.getStyleClass().add("studyboard-card");

        });
        return pane;
    }

    // Build a section row showing progress and the appropriate study action.
    private HBox sectionRow(SectionProgress progress, boolean recommended) {
        var section = progress.section();
        var count = progress.counts();
        Label name = new Label(section.getTitle() + (!section.isRequired() ? " (optional)" : ""));
        name.getStyleClass().add("plan-summary");
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        VBox text = new VBox(4, name, new Label((recommended ? "Up next" : progress.state()) + " · " + count.done()
                + " / " + count.total() + " cards"));
        text.getChildren().get(1).getStyleClass().add("muted-text");
        HBox.setHgrow(text, Priority.ALWAYS);
        Button action = new Button(count.complete() ? "Review" : count.done() > 0 ? "Resume" : "Start");
        action.setDisable(count.total() == 0);
        action.setMinWidth(100);
        action.getStyleClass().add(recommended ? "primary-button" : "secondary-button");
        action.setOnAction(event -> shell.openLearningSession(section.getId(), !count.complete()));
        HBox row = new HBox(14, text, action);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("section-row");
        if (recommended)
            row.getStyleClass().add("current-step");
        return row;
    }
}
