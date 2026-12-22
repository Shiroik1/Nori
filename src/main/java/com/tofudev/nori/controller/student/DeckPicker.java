package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.FlashcardService;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;

final class DeckPicker {
    private final FlashcardService flashcards = new FlashcardService();
    private String preferredDeck;

    // Build the control for selecting a flashcard deck.
    VBox picker(String action, FlashcardService.Draft draft) {
        Button open = new Button(action);
        open.getStyleClass().add("secondary-button");
        FlowPane controls = new FlowPane(8, 8, open);
        controls.setAlignment(Pos.CENTER);
        controls.setPrefWrapLength(135);
        Label feedback = new Label();
        feedback.getStyleClass().add("muted-text");
        feedback.setWrapText(true);
        feedback.managedProperty().bind(feedback.textProperty().isNotEmpty());

        open.setOnAction(event -> {
            ComboBox<String> deck = new ComboBox<>();
            try {
                deck.getItems().setAll(flashcards.personalDecks());
            } catch (SQLException | IllegalStateException ex) {
                feedback.setText("Unable to load decks. Check your connection and database script 14.");
                return;
            }
            deck.setEditable(true);
            deck.setPrefWidth(235);
            deck.setPromptText("Choose or type a deck");
            deck.setValue(preferredDeck == null ? draft.deck() : preferredDeck);
            Button save = new Button("Save");
            save.getStyleClass().add("primary-button");
            Button cancel = new Button("Cancel");
            cancel.getStyleClass().add("secondary-button");
            cancel.setOnAction(e -> {
                controls.setPrefWrapLength(135);
                controls.getChildren().setAll(open);
                feedback.setText("");
            });
            save.setOnAction(e -> {
                try {
                    String name = deck.getEditor().getText().strip();
                    boolean added = flashcards.addWord(name, draft);
                    preferredDeck = name;
                    feedback.setText((added ? "Saved to " : "Already in ") + name + ".");
                    controls.setPrefWrapLength(135);
                    controls.getChildren().setAll(open);
                } catch (IllegalArgumentException | IllegalStateException ex) {
                    feedback.setText(ex.getMessage());
                } catch (SQLException ex) {
                    feedback.setText("Could not confirm the save. Retry when connected.");
                }
            });
            feedback.setText("Choose a personal deck or type a new name.");
            controls.setPrefWrapLength(425);
            controls.getChildren().setAll(deck, save, cancel);
        });
        return new VBox(4, controls, feedback);
    }
}
