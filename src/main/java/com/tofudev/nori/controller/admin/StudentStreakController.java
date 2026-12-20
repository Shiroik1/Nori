package com.tofudev.nori.controller.admin;

import com.tofudev.nori.service.StreakService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import java.sql.SQLException;

public class StudentStreakController {
    @FXML private VBox rows;
    @FXML private Label message;

    @FXML private void initialize() {
        try {
            var students=new StreakService().studentSummaries();
            message.setText(students.isEmpty()?"No students yet.":"Study days across all courses");
            for(var student:students) {
                Label name=new Label(student.name());
                name.getStyleClass().add("learning-heading");
                Label summary=new Label("Current streak  "+student.current()+"    ·    Longest  "+student.longest()
                        +"    ·    Total days  "+student.total());
                VBox row=new VBox(6,name,summary);
                row.getStyleClass().add("studyboard-card");
                rows.getChildren().add(row);
            }
        } catch(IllegalStateException ex) {message.setText(ex.getMessage());}
        catch(SQLException ex) {message.setText("Unable to load student streaks.");}
    }
}
