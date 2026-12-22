package com.tofudev.nori.controller.student;

import com.tofudev.nori.dao.LibraryDAO.Entry;
import com.tofudev.nori.service.StudentProgressService;
import com.tofudev.nori.service.StudyContentService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.sql.SQLException;
import java.util.*;

public class LibraryController {
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> courseFilter;
    @FXML
    private ComboBox<String> categoryFilter;
    @FXML
    private ListView<Entry> cards;
    @FXML
    private Label countLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private Button viewButton, flashButton;
    private StudentShellController shell;
    private List<Entry> entries = List.of();

    // Connect the controller to the shell for navigation.
    public void setShell(StudentShellController shell) {
        this.shell = shell;
        try {
            entries = new StudyContentService().library();
            courseFilter.getItems().add("All courses");
            courseFilter.getItems().addAll(entries.stream().map(Entry::course).distinct().sorted().toList());
            categoryFilter.getItems().add("All categories");
            categoryFilter.getItems().addAll(
                    entries.stream().map(e -> StudentProgressService.category(e.type())).distinct().sorted().toList());
            courseFilter.getSelectionModel().selectFirst();
            categoryFilter.getSelectionModel().selectFirst();
            searchField.textProperty().addListener((obs, old, value) -> filter());
            courseFilter.valueProperty().addListener((obs, old, value) -> filter());
            categoryFilter.valueProperty().addListener((obs, old, value) -> filter());
            cards.setCellFactory(list -> new ListCell<>() {
                // Refresh the cell contents and clear recycled cells when empty.
                @Override
                protected void updateItem(Entry entry, boolean empty) {
                    super.updateItem(entry, empty);
                    setText(null);
                    setGraphic(null);
                    if (empty || entry == null)
                        return;
                    Label title = new Label(entry.title());
                    title.getStyleClass().add("learning-heading");
                    Label subtitle = new Label(entry.course() + " · " + entry.lesson() + " · " + entry.section());
                    subtitle.setWrapText(true);
                    subtitle.getStyleClass().add("muted-text");
                    setGraphic(new VBox(4, title, subtitle));
                }
            });
            cards.setPlaceholder(new Label("Study cards on the Roadmap to add them here."));
            flashButton.disableProperty().bind(cards.getSelectionModel().selectedItemProperty().isNull());
            viewButton.disableProperty().bind(cards.getSelectionModel().selectedItemProperty().isNull());
            cards.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && cards.getSelectionModel().getSelectedItem() != null)
                    handleView();
            });
            filter();
        } catch (SQLException | IllegalStateException e) {
            errorLabel.setText("Unable to load the library. Check your database connection.");
            e.printStackTrace();
        }
    }

    // Apply the current search and selection filters to the displayed items.
    private void filter() {
        String search = searchField.getText().strip().toLowerCase(Locale.ROOT);
        String course = courseFilter.getValue(), category = categoryFilter.getValue();
        List<Entry> results = entries.stream()
                .filter(e -> (course == null || course.equals("All courses") || course.equals(e.course()))
                        && (category == null || category.equals("All categories")
                                || category.equals(StudentProgressService.category(e.type())))
                        && (e.title() + " " + e.course() + " " + e.lesson() + " " + e.section() + " " + e.searchText())
                                .toLowerCase(Locale.ROOT).contains(search))
                .toList();
        cards.getItems().setAll(results);
        countLabel.setText(results.size() + " / " + entries.size() + " studied cards");
        cards.setPlaceholder(new Label(
                entries.isEmpty() ? "Study cards on the Roadmap to add them here." : "No cards match your filters."));
    }

    // Create or open a flashcard draft from the selected library item.
    @FXML
    private void handleFlashcard() {
        Entry entry = cards.getSelectionModel().getSelectedItem();
        if (entry != null)
            shell.openFlashcards(entry.cardId(), List.of());
    }

    // Open the selected studied library card.
    @FXML
    private void handleView() {
        Entry entry = cards.getSelectionModel().getSelectedItem();
        if (entry != null)
            shell.openLibraryCard(entry.cardId());
    }

    // Handle navigation to the roadmap view.
    @FXML
    private void handleRoadmap() {
        shell.openRoadmap();
    }
}
