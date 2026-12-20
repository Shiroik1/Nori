package com.tofudev.nori.controller.admin;

import com.tofudev.nori.dao.MonitoringDAO;
import com.tofudev.nori.dao.MonitoringDAO.Choice;
import com.tofudev.nori.service.MonitoringService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import java.sql.SQLException;

public class ClassController {
    private final MonitoringDAO dao=new MonitoringDAO();
    @FXML private VBox controls,links,audit;
    @FXML private TextField name,username,displayName;
    @FXML private PasswordField password,repeat;
    @FXML private Label message;
    @FXML private ComboBox<Choice> groups,teachers;

    @FunctionalInterface private interface Change {void apply() throws SQLException;}

    @FXML private void initialize() {run(()->{},"");}

    private void run(Change change,String success) {
        message.getStyleClass().removeAll("error-label","learning-correct");
        try {
            if(!dao.admin()) throw new IllegalStateException("Only the system administrator manages class access.");
            change.apply();
            groups.getItems().setAll(dao.classes());
            teachers.getItems().setAll(dao.teachers());
            links.getChildren().clear();
            var assigned=dao.classLinks();
            if(assigned.isEmpty()) links.getChildren().add(new Label("No teachers assigned yet."));
            for(String row:assigned) links.getChildren().add(new Label(row));
            audit.getChildren().clear();
            for(String row:dao.auditLog()) {
                var label=new Label(row);label.setWrapText(true);audit.getChildren().add(label);
            }
            controls.setVisible(true);
            controls.setManaged(true);
            message.getStyleClass().add("learning-correct");
            message.setText(success);
        } catch(IllegalArgumentException e) {
            message.getStyleClass().add("error-label");message.setText(e.getMessage());
        } catch(IllegalStateException | SQLException e) {
            if(e instanceof IllegalStateException) {controls.setVisible(false);controls.setManaged(false);}
            message.getStyleClass().add("error-label");
            message.setText(e instanceof IllegalStateException?e.getMessage():
                    e instanceof SQLException sql && sql.getErrorCode()==1062?"This name or username is already taken.":
                            "Could not confirm class data. Check script 15 and reopen Classes.");
        }
    }

    @FXML private void create() {
        run(()->{dao.createClass(name.getText());name.clear();},"Class created.");
    }
    @FXML private void createTeacher() {
        run(()->{
            if(!password.getText().equals(repeat.getText())) throw new IllegalArgumentException("Passwords do not match.");
            new MonitoringService().createTeacher(username.getText(),displayName.getText(),password.getText());
            username.clear();displayName.clear();
        },"Teacher created. Assign a class to grant student access.");
        password.clear();repeat.clear();
    }
    @FXML private void grant() {assign(true);}
    @FXML private void revoke() {assign(false);}
    private void assign(boolean grant) {
        run(()->{
            if(groups.getValue()==null || teachers.getValue()==null) throw new IllegalArgumentException("Select a class and teacher.");
            dao.assignTeacher(teachers.getValue().id(),groups.getValue().id(),grant);
        },grant?"Teacher assigned.":"Access removed.");
    }
}
