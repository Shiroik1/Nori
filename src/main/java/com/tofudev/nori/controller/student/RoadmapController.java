package com.tofudev.nori.controller.student;

import com.tofudev.nori.dao.*;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;
import java.util.Map;

public class RoadmapController {
    @FXML private VBox curriculumList;
    @FXML private Label errorLabel;
    private StudentShellController shell;

    public void setShell(StudentShellController shell) {
        this.shell = shell;
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        try {
            var counts = new SectionProgressDAO().findForStudent(SessionManager.getCurrentUser().getId());
            for (Course course : new CourseDAO().findSelectableCourses()) showCourse(course, counts);
        } catch (SQLException e) {
            curriculumList.getChildren().clear();
            errorLabel.setText("Could not load the roadmap. Check the connection and curriculum setup.");
            errorLabel.setVisible(true);
            e.printStackTrace();
        }
    }

    private void showCourse(Course course, Map<Long, SectionProgressDAO.Counts> counts) throws SQLException {
        Label title = new Label(course.getTitle());
        title.getStyleClass().add("course-title");
        Label summary = new Label();
        ProgressBar progress = new ProgressBar(0);
        progress.setMaxWidth(Double.MAX_VALUE);
        VBox header = new VBox(8, title, summary, progress);
        header.getStyleClass().add("studyboard-card");
        curriculumList.getChildren().add(header);
        int done = 0, total = 0, drafts = 0;
        boolean expanded = false;
        boolean fundamentals = "FUNDAMENTALS".equals(course.getCode());
        int passed = 0;
        FundamentalsAssessmentDAO assessments = new FundamentalsAssessmentDAO();
        for (Lesson lesson : new LessonDAO().findByCourseId(course.getId())) {
            if (!lesson.isPublished()) { drafts++; continue; }
            VBox rows = new VBox(8);
            int completed = 0;
            for (Section section : new SectionDAO().findByLessonId(lesson.getId())) {
                if ("ASSESSMENT".equals(section.getSectionType())) continue;
                var count = counts.getOrDefault(section.getId(), new SectionProgressDAO.Counts(0, 0));
                if (count.complete()) completed++;
                rows.getChildren().add(sectionRow(section, count));
            }
            int size = rows.getChildren().size();
            boolean lessonPassed = false;
            if (fundamentals) {
                var status = assessments.status(lesson.getId());
                lessonPassed = status.best() >= FundamentalsAssessmentDAO.PASS;
                if (lessonPassed && completed == size) passed++;
                Label info = new Label(status.best() < 0 ? "Lesson assessment · Pass with 12 / 15"
                        : (lessonPassed ? "Passed" : "Try again") + " · Best score " + status.best() + " / 15");
                info.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(info, Priority.ALWAYS);
                Button test = new Button(status.unfinished() ? "Resume assessment" :
                        status.best() >= 0 ? "Retake assessment" : "Start assessment");
                test.getStyleClass().add("secondary-button");
                test.setDisable(size == 0 || completed < size);
                test.setOnAction(event -> shell.openAssessment(lesson.getId()));
                HBox testRow = new HBox(12, info, test);
                testRow.setAlignment(Pos.CENTER_LEFT);
                testRow.getStyleClass().add("section-row");
                rows.getChildren().add(testRow);
            }
            TitledPane pane = new TitledPane(lesson.getTitle() + "    " + completed + " / " + size + " sections", rows);
            pane.setExpanded(!expanded && (completed < size || (fundamentals && !lessonPassed)));
            expanded |= pane.isExpanded();
            curriculumList.getChildren().add(pane);
            done += completed;
            total += size;
        }
        progress.setVisible(total > 0);
        progress.setManaged(total > 0);
        if (fundamentals && total > 0) {
            progress.setProgress((double) (done + passed) / (total + 3));
            summary.setText((passed == 3 && done == total ? "Course complete  ·  " : "")
                    + done + " / " + total + " sections  ·  " + passed + " / 3 lessons passed");
            return;
        }
        if (total > 0) progress.setProgress((double) done / total);
        summary.setText(total == 0 ? "Coming soon" : done + " / " + total + " sections completed"
                + (done == total ? "  ·  All study and practice cards complete" : "")
                + (drafts > 0 ? "  ·  More lessons coming soon" : ""));
    }

    private HBox sectionRow(Section section, SectionProgressDAO.Counts count) {
        Label name = new Label(section.getTitle());
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Label numbers = new Label(count.done() + " / " + count.total());
        numbers.getStyleClass().add("muted-text");
        Button action = new Button(count.complete() ? "Review" : count.done() > 0 ? "Resume" : "Start");
        action.setDisable(count.total() == 0);
        action.setMinWidth(100);
        action.getStyleClass().add(count.complete() ? "secondary-button" : "primary-button");
        action.setOnAction(event -> shell.openLearningSession(section.getId(), !count.complete()));
        HBox row = new HBox(14, name, numbers, action);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("section-row");
        return row;
    }
}
