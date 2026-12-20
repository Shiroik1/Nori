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
        int publishedLessons = 0;
        int passed = 0;
        LessonAssessmentDAO assessments = new LessonAssessmentDAO();
        for (Lesson lesson : new LessonDAO().findByCourseId(course.getId())) {
            if (!lesson.isPublished()) { drafts++; continue; }
            publishedLessons++;
            VBox rows = new VBox(8);
            int completed = 0;
            for (Section section : new SectionDAO().findByLessonId(lesson.getId())) {
                if ("ASSESSMENT".equals(section.getSectionType())) continue;
                var count = counts.getOrDefault(section.getId(), new SectionProgressDAO.Counts(0, 0));
                if (count.complete()) completed++;
                rows.getChildren().add(sectionRow(section, count));
            }
            int size = rows.getChildren().size();
            var status=assessments.status(lesson.getId());
            boolean lessonComplete=status.passed() && status.requiredComplete();
            if(lessonComplete) passed++;
            String description;
            if(lessonComplete) description="Lesson complete";
            else if(status.openAttempt()!=null) description="Assessment in progress";
            else if(!status.requiredComplete()) description="Finish required cards to unlock";
            else if(status.bankSize()<LessonAssessmentDAO.MIN_BANK) description="Assessment bank coming soon";
            else description="Assessment · Pass with 12 / 15";
            if(status.best()>=0) description+=" · Best "+status.best()+" / 15";
            Label info=new Label(description);
            info.setWrapText(true);
            info.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(info,Priority.ALWAYS);
            Button test=new Button("Assessment & history");
            test.getStyleClass().add("secondary-button");
            test.setOnAction(event -> shell.openAssessment(lesson.getId()));
            HBox testRow=new HBox(12,info,test);
            testRow.setAlignment(Pos.CENTER_LEFT);
            testRow.getStyleClass().add("section-row");
            rows.getChildren().add(testRow);
            TitledPane pane = new TitledPane(lesson.getTitle() + "    " + completed + " / " + size + " sections" + (lessonComplete ? " · Passed" : ""), rows);
            pane.setExpanded(!expanded && !lessonComplete);
            expanded |= pane.isExpanded();
            curriculumList.getChildren().add(pane);
            done += completed;
            total += size;
        }
        int lessonCount=publishedLessons+drafts;
        progress.setVisible(publishedLessons>0);
        progress.setManaged(publishedLessons>0);
        if(publishedLessons>0) progress.setProgress((double)passed/lessonCount);
        summary.setText(publishedLessons==0?"Coming soon":
                (passed==lessonCount?"Course complete · ":"")
                +passed+" / "+lessonCount+" lessons completed · "+done+" / "+total+" published sections studied"
                +(drafts>0?" · More lessons coming soon":""));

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
