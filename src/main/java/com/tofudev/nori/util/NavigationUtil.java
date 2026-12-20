package com.tofudev.nori.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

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
        if(stage.getScene() == null){
            Scene scene = new Scene(root);
            applyStylesheets(scene);
            stage.setScene(scene);
        }
        else {
            stage.getScene().setRoot(root);
        }
        stage.sizeToScene();
        stage.centerOnScreen();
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
