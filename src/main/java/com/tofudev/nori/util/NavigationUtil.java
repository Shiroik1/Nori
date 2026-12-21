package com.tofudev.nori.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.stage.Screen;
import javafx.scene.control.ScrollPane;
import javafx.css.PseudoClass;

import java.io.IOException;
import java.net.URL;

public final class NavigationUtil {
    private static Stage stage;

    private NavigationUtil(){

    }

    public static void initialize(Stage primaryStage){
        stage = primaryStage;
    }

    public static void navigate(String fxmlPath)throws IOException{
        if(stage == null){
            throw new IllegalStateException("NavigationUtil has not been initialized.");
        }

        URL resource = NavigationUtil.class.getResource(fxmlPath);
        if(resource == null){
            throw new IOException("FXML resource not found: " + fxmlPath);
        }

        FXMLLoader loader = new FXMLLoader(resource);
        Parent root = loader.load();
        boolean workspace = root.getStyleClass().contains("workspace");
        if (workspace) {
            var compact = PseudoClass.getPseudoClass("compact");
            Parent shell = root;
            shell.layoutBoundsProperty().addListener((obs, old, size) ->
                    shell.pseudoClassStateChanged(compact, size.getWidth() < 1030 || size.getHeight() < 660));
        } else {
            var scroll = new ScrollPane(root);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            scroll.setPrefViewportWidth(root.prefWidth(-1));
            scroll.setPrefViewportHeight(root.prefHeight(-1));
            root = scroll;
        }
        if(stage.getScene() == null){
            Scene scene = new Scene(root);
            applyStylesheets(scene);
            stage.setScene(scene);
        }
        else {
            stage.getScene().setRoot(root);
        }
        var screen = Screen.getScreensForRectangle(stage.getX(), stage.getY(), 1, 1)
                .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        stage.setMinWidth(Math.min(screen.getWidth(), workspace ? 820 : 440));
        stage.setMinHeight(Math.min(screen.getHeight(), 480));
        if (!stage.isMaximized() && !stage.isFullScreen()) {
            stage.sizeToScene();
            stage.setWidth(Math.min(screen.getWidth(), workspace ? 1100 : 900));
            stage.setHeight(Math.min(screen.getHeight(), workspace ? 730 : 690));
            stage.centerOnScreen();
        }
    }

    public static void setTitle(String title){
        stage.setTitle(title);
    }

    public static Stage getStage(){
        return stage;
    }

    public static Alert alert(Alert.AlertType type, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.getDialogPane().getStylesheets().add(NavigationUtil.class.getResource("/css/main.css").toExternalForm());
        return alert;
    }

    public static Alert alert(Alert.AlertType type) {
        return alert(type, "");
    }

    private static void applyStylesheets(Scene scene) throws IOException {
        URL stylesheet = NavigationUtil.class.getResource("/css/main.css");

        if(stylesheet == null){
            throw new IOException("CSS stylesheet not found.");
        }

        scene.getStylesheets().add(stylesheet.toExternalForm());
    }
}
