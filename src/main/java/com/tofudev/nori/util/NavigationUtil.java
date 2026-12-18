package com.tofudev.nori.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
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
            stage.setScene(new Scene(root));
        }
        else {
            stage.getScene().setRoot(root);
        }
        stage.sizeToScene();
    }

    public static void setTitle(String title){
        stage.setTitle(title);
    }

    public static Stage getStage(){
        return stage;
    }
}
