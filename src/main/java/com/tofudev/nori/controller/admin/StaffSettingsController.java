package com.tofudev.nori.controller.admin;

import com.tofudev.nori.dao.CurriculumDAO;
import com.tofudev.nori.util.NavigationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.sql.SQLException;

public class StaffSettingsController {
    private final CurriculumDAO dao = new CurriculumDAO();
    @FXML
    private ComboBox<CurriculumDAO.Teacher> teachers;
    @FXML
    private Label message;

    // Initialize controls and load the data required for this screen.
    @FXML
    private void initialize() {
        refresh(null);
    }

    // Change the selected account’s active status.
    @FXML
    private void toggle() {
        var teacher = teachers.getValue();
        if (teacher == null) {
            message.setText("Select a teacher first.");
            return;
        }
        if (NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                (teacher.active() ? "Disable" : "Enable") + " access for " + teacher.name() + "?", ButtonType.OK,
                ButtonType.CANCEL).showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
            refresh(teacher);
    }

    // Reload saved data and update the controls.
    private void refresh(CurriculumDAO.Teacher teacher) {
        try {
            if (teacher != null)
                dao.toggle(teacher);
            teachers.getItems().setAll(dao.teachers());
            message.setText(teacher == null ? "" : teacher.name() + (teacher.active() ? " disabled." : " enabled."));
        } catch (SQLException | IllegalStateException e) {
            message.setText("Unable to manage teacher access. Check administrator access and connection.");
        }
    }
}
