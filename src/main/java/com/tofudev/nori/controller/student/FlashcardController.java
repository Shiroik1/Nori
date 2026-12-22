package com.tofudev.nori.controller.student;

import com.tofudev.nori.util.NavigationUtil;
import com.tofudev.nori.model.Flashcard;
import com.tofudev.nori.model.Flashcard.Rating;
import com.tofudev.nori.service.DailyPlanService;
import com.tofudev.nori.service.FlashcardService;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class FlashcardController {
    @FXML
    private VBox browse, editor, review, answerBox;
    @FXML
    private Label dueCount, weakCount, totalCount, editTitle, position, deckLabel, prompt, answer, noteLabel, error;
    @FXML
    private Button hiragana, katakana;
    @FXML
    private Button dueButton, weakButton, allButton, editButton, archiveButton, singleButton, leaveButton, revealButton;
    @FXML
    private ComboBox<String> decks, deckName;
    @FXML
    private TextField search;
    @FXML
    private TextArea front, back, notes;
    @FXML
    private ListView<Flashcard> list;
    @FXML
    private ProgressBar bar;
    @FXML
    private FlowPane ratings;
    private final FlashcardService service = new FlashcardService();
    private StudentShellController shell;
    private List<Flashcard> cards = List.of(), queue = List.of();
    private Flashcard editing;
    private boolean daily, fromLibrary;
    private int index;

    // Load available decks and configure the requested flashcard view.
    public void start(StudentShellController shell, Long source, List<Long> assigned) throws SQLException {
        this.shell = shell;
        daily = !assigned.isEmpty();
        fromLibrary = source != null;
        list.setCellFactory(view -> new ListCell<>() {
            // Refresh the cell contents and clear recycled cells when empty.
            @Override
            protected void updateItem(Flashcard card, boolean empty) {
                super.updateItem(card, empty);
                setGraphic(null);
                if (empty || card == null)
                    return;
                String text = card.front().replaceAll("\\s+", " ");
                Label title = new Label(text);
                title.maxWidthProperty().bind(view.widthProperty().subtract(60));
                title.getStyleClass().add("learning-heading");
                Label detail = new Label(card.deckLabel() + "  ·  " + card.scheduleLabel() + "  ·  " + card.reviews()
                        + " reviews" + (card.rating() == null ? "" : "  ·  " + card.rating()));
                detail.getStyleClass().add("muted-text");
                detail.maxWidthProperty().bind(view.widthProperty().subtract(60));
                setGraphic(new VBox(4, title, detail));
            }
        });
        var selected = list.getSelectionModel().selectedItemProperty();
        singleButton.disableProperty().bind(selected.isNull());
        var readOnly = javafx.beans.binding.Bindings
                .createBooleanBinding(() -> selected.get() == null || selected.get().builtIn(), selected);
        editButton.disableProperty().bind(readOnly);
        archiveButton.disableProperty().bind(readOnly);
        search.textProperty().addListener((obs, old, value) -> filter());
        decks.valueProperty().addListener((obs, old, value) -> filter());
        reload(null);
        if (fromLibrary) {
            var draft = service.fromLibrary(source);
            showEditor(null, draft.deck(), draft.front(), draft.back(), "");
        } else if (daily) {
            Map<Long, Flashcard> byId = cards.stream().collect(Collectors.toMap(Flashcard::id, c -> c));
            begin(assigned.stream().map(byId::get).filter(Objects::nonNull)
                    .filter(c -> c.dueOn(DailyPlanService.today())).toList());
        }
    }

    // Reload saved data and refresh the visible list.
    private void reload(String selected) throws SQLException {
        cards = service.list();
        shortcut(hiragana, "Hiragana", "あ");
        shortcut(katakana, "Katakana", "ア");
        var names = cards.stream()
                .sorted(Comparator.comparing(Flashcard::builtIn).reversed().thenComparing(Flashcard::deck))
                .map(Flashcard::deckLabel).distinct().toList();
        decks.getItems().setAll("All decks");
        decks.getItems().addAll(names);
        deckName.getItems()
                .setAll(cards.stream().filter(c -> !c.builtIn()).map(Flashcard::deck).distinct().sorted().toList());
        decks.getSelectionModel().select(selected == null ? 0 : Math.max(0, names.indexOf(selected) + 1));
        filter();
        show(browse);
    }

    // Select the requested built-in flashcard deck.
    private void shortcut(Button button, String name, String symbol) {
        var deck = cards.stream().filter(c -> c.builtIn() && c.deck().equals(name)).toList();
        button.setDisable(deck.isEmpty());
        long started = deck.stream().filter(c -> !c.unstarted()).count();
        button.setText(symbol + "   " + name + "   ·   "
                + (deck.isEmpty() ? "Unavailable" : started + " / " + deck.size() + " studied"));
        button.setOnAction(event -> {
            search.clear();
            decks.setValue(deck.getFirst().deckLabel());
            begin(deck);
        });
    }

    // Apply the current search and selection filters to the displayed items.
    private void filter() {
        String query = search.getText().strip().toLowerCase(Locale.ROOT);
        var filtered = cards.stream().filter(
                c -> decks.getSelectionModel().getSelectedIndex() <= 0 || c.deckLabel().equals(decks.getValue()))
                .filter(c -> (c.front() + " " + c.back() + " " + c.notes()).toLowerCase(Locale.ROOT).contains(query))
                .toList();
        list.getItems().setAll(filtered);
        list.setPlaceholder(new Label(cards.isEmpty() ? "Create your first card or choose a studied card from Library."
                : "No cards match your search."));
        var today = DailyPlanService.today();
        long due = filtered.stream().filter(c -> c.dueOn(today)).count();
        long weak = filtered.stream().filter(Flashcard::weak).count();
        dueCount.setText(Long.toString(due));
        weakCount.setText(Long.toString(weak));
        totalCount.setText(Integer.toString(filtered.size()));
        dueButton.setDisable(due == 0);
        weakButton.setDisable(weak == 0);
        allButton.setDisable(filtered.isEmpty());
    }

    // Determine whether the item matches the currently selected filters.
    private static void visible(Node node, boolean value) {
        node.setVisible(value);
        node.setManaged(value);
    }

    // Display the supplied item or view.
    private void show(VBox pane) {
        for (var view : List.of(browse, editor, review))
            visible(view, view == pane);
        error.setText("");
    }

    // Load previously studied material available for review.
    @FXML
    private void library() {
        shell.openLibrary();
    }

    // Create the new record from the supplied values.
    @FXML
    private void create() {
        showEditor(null, deckName.getItems().contains(decks.getValue()) ? decks.getValue() : "Personal", "", "", "");
    }

    // Open the selected record for editing.
    @FXML
    private void edit() {
        var c = list.getSelectionModel().getSelectedItem();
        if (c != null)
            showEditor(c, c.deck(), c.front(), c.back(), c.notes());
    }

    // Populate and open the editor for the selected item.
    private void showEditor(Flashcard original, String deck, String question, String solution, String memo) {
        editing = original;
        editTitle.setText(original == null ? "New flashcard" : "Edit flashcard");
        deckName.setValue(deck);
        deckName.getEditor().setText(deck);
        front.setText(question);
        back.setText(solution);
        notes.setText(memo);
        show(editor);
    }

    // Cancel the current operation and return to the previous view.
    @FXML
    private void cancel() {
        if (fromLibrary)
            shell.openLibrary();
        else
            show(browse);
    }

    // Validate and persist the supplied data.
    @FXML
    private void save() {
        String deck = deckName.getEditor().getText().strip();
        try {
            service.save(editing, deck, front.getText(), back.getText(), notes.getText());
            fromLibrary = false;
            search.clear();
            refresh(deck);
        } catch (SQLException ex) {
            error.setText("Could not confirm the save. Reopen Flashcards before retrying.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            error.setText(ex.getMessage());
        }
    }

    // Reload saved data and update the controls.
    private void refresh(String deck) {
        show(browse);
        try {
            reload(deck);
        } catch (SQLException | IllegalStateException e) {
            cards = List.of();
            filter();
            error.setText("Could not refresh your cards. Reopen Flashcards.");
        }
    }

    // Change whether the selected flashcard is available for review.
    @FXML
    private void archive() {
        var card = list.getSelectionModel().getSelectedItem();
        if (card == null)
            return;
        Alert confirm = NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                "This removes the card from your decks and future reviews. Review history is retained.",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Archive this flashcard?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK)
            return;
        try {
            service.archive(card);
            refresh(decks.getValue());
        } catch (SQLException | IllegalStateException ex) {
            error.setText("Could not archive this card. Refresh and try again.");
        }
    }

    // Start a review of flashcards due for study.
    @FXML
    private void due() {
        var today = DailyPlanService.today();
        begin(list.getItems().stream().filter(c -> c.dueOn(today)).toList());
    }

    // Determine whether the flashcard needs additional practice.
    @FXML
    private void weak() {
        begin(list.getItems().stream().filter(Flashcard::weak).toList());
    }

    // Start a review of all eligible flashcards.
    @FXML
    private void all() {
        begin(List.copyOf(list.getItems()));
    }

    // Open the selected individual flashcard.
    @FXML
    private void single() {
        var card = list.getSelectionModel().getSelectedItem();
        if (card != null)
            begin(List.of(card));
    }

    // Initialize the selected review session.
    private void begin(List<Flashcard> items) {
        queue = items;
        index = 0;
        leaveButton.setText(daily ? "Return to Studyboard" : "Back to decks");
        show(review);
        render();
    }

    // Update the current view from its latest state.
    private void render() {
        visible(answerBox, false);
        visible(ratings, false);
        visible(revealButton, index < queue.size());
        bar.setProgress(queue.isEmpty() ? 1 : index / (double) queue.size());
        if (index == queue.size()) {
            position.setText("Review complete");
            prompt.setText(
                    index == 0 ? "No reviews remaining" : index + " card" + (index == 1 ? "" : "s") + " reviewed");
            deckLabel.setText("Your schedule is up to date for this session.");
            return;
        }
        var card = queue.get(index);
        position.setText("Card " + (index + 1) + " of " + queue.size());
        deckLabel.setText(card.deckLabel() + "  ·  " + card.scheduleLabel());
        prompt.setText(card.front());
        answer.setText(card.back());
        noteLabel.setText(card.notes());
        visible(noteLabel, !card.notes().isBlank());
        ratings.getChildren().clear();
        ratings.setDisable(false);
        for (Rating rating : Rating.values()) {
            String name = rating.name().toLowerCase(Locale.ROOT);
            int days = rating.days(card.interval());
            Button button = new Button(Character.toUpperCase(name.charAt(0)) + name.substring(1) + " · " + days
                    + (days == 1 ? " day" : " days"));
            button.getStyleClass().addAll("secondary-button", "rating-" + name);
            button.setOnAction(event -> rate(card, rating));
            ratings.getChildren().add(button);
        }
    }

    // Create or reveal optional study support.
    @FXML
    private void reveal() {
        visible(revealButton, false);
        visible(answerBox, true);
        visible(ratings, true);
    }

    // Record a review rating and proceed through the session.
    private void rate(Flashcard card, Rating rating) {
        if (!ratings.isVisible() || ratings.isDisabled() || queue.get(index) != card)
            return;
        ratings.setDisable(true);
        try {
            service.rate(card, rating);
            index++;
            render();
        } catch (SQLException | IllegalStateException ex) {
            error.setText("Could not confirm the rating. Leave this session to reload your saved progress.");
        }
    }

    // Return from the current view.
    @FXML
    private void leave() {
        if (daily)
            shell.openStudyboard();
        else
            refresh(decks.getValue());
    }
}
