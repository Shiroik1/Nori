package com.tofudev.nori;

import com.tofudev.nori.util.NavigationUtil;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class NoriApplication extends Application {
    // Configure the primary stage and display the sign-in screen.
    @Override
    public void start(Stage stage) throws IOException {

        NavigationUtil.initialize(stage);
        NavigationUtil.setTitle("Nori");
        NavigationUtil.navigate("/fxml/auth/login.fxml");

        stage.show();
    }
}
