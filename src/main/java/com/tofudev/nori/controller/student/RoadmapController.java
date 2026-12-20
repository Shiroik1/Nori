package com.tofudev.nori.controller.student;

import com.tofudev.nori.service.StudentProgressService;
import com.tofudev.nori.service.StudentProgressService.*;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.SQLException;

public class RoadmapController {
    @FXML private VBox curriculumList;
    @FXML private Label errorLabel;
    private StudentShellController shell;

    public void setShell(StudentShellController shell) {
        this.shell=shell;
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);
        try {
            for(CourseProgress course:new StudentProgressService().roadmap()) showCourse(course);
        } catch(SQLException | IllegalStateException e) {
            curriculumList.getChildren().clear();
            errorLabel.setText("Could not load the roadmap. Check the database connection and curriculum setup.");
            errorLabel.setVisible(true);
            e.printStackTrace();
        }
    }

    private void showCourse(CourseProgress course) {
        VBox header=new VBox(8);
        header.getStyleClass().add("studyboard-card");
        Label title=new Label(course.course().getTitle());
        title.getStyleClass().add("course-title");
        header.getChildren().add(title);
        if(!course.course().isSelectable() || course.lessons().isEmpty()) {
            header.getChildren().add(new Label("Coming soon"));
            curriculumList.getChildren().add(header);
            return;
        }
        int completed=course.completedLessons(), total=course.lessons().size();
        Label summary=new Label((course.complete()?"Course complete · ":"")+completed+" / "+total+" lessons completed");
        ProgressBar progress=new ProgressBar((double)completed/total);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.getStyleClass().add("learning-progress");
        header.getChildren().addAll(summary,progress);
        curriculumList.getChildren().add(header);
        VBox lessonRows=new VBox(8);
        boolean expanded=false;
        for(LessonProgress lesson:course.lessons()) {
            if(lesson.assessment()==null || !lesson.lesson().isPublished()) {
                Label draft=new Label(lesson.lesson().getTitle()+"  ·  Coming soon");
                draft.getStyleClass().addAll("studyboard-card","muted-text");
                draft.setMaxWidth(Double.MAX_VALUE);
                lessonRows.getChildren().add(draft);
                continue;
            }
            VBox rows=new VBox(8);
            for(SectionProgress section:lesson.sections()) rows.getChildren().add(sectionRow(section));
            var status=lesson.assessment();
            String description=lesson.state().label();
            if(status.best()>=0) description+=" · Best "+status.best()+" / 15";
            if(!status.requiredComplete() && lesson.counts().total()>0) description+=" · Finish required cards to unlock";
            Label info=new Label(description);
            info.setWrapText(true);
            HBox.setHgrow(info,Priority.ALWAYS);
            info.setMaxWidth(Double.MAX_VALUE);
            Button test=new Button("Assessment & history");
            test.getStyleClass().add("secondary-button");
            test.setOnAction(event->shell.openAssessment(lesson.lesson().getId()));
            HBox testRow=new HBox(12,info,test);
            testRow.setAlignment(Pos.CENTER_LEFT);
            testRow.getStyleClass().add("section-row");
            rows.getChildren().add(testRow);
            TitledPane pane=new TitledPane(lesson.lesson().getTitle()+" · "+lesson.state().label()+" · "+
                    lesson.completedSections()+"/"+lesson.sections().size()+" sections",rows);
            pane.setExpanded(!expanded && !lesson.complete());
            expanded|=pane.isExpanded();
            lessonRows.getChildren().add(pane);
        }
        TitledPane coursePane=new TitledPane("Lessons · "+course.publishedLessons()+" / "+total+" published",lessonRows);
        coursePane.setExpanded(course.publishedLessons()>0 && !course.complete());
        curriculumList.getChildren().add(coursePane);
    }

    private HBox sectionRow(SectionProgress progress) {
        var section=progress.section();
        var count=progress.counts();
        Label name=new Label(section.getTitle()+(!section.isRequired()?" (optional)":""));
        name.setWrapText(true);
        name.setMaxWidth(Double.MAX_VALUE);
        VBox text=new VBox(4,name,new Label(progress.state()+" · "+count.done()+" / "+count.total()+" cards"));
        text.getChildren().get(1).getStyleClass().add("muted-text");
        HBox.setHgrow(text,Priority.ALWAYS);
        Button action=new Button(count.complete()?"Review":count.done()>0?"Resume":"Start");
        action.setDisable(count.total()==0);
        action.setMinWidth(100);
        action.getStyleClass().add(count.complete()?"secondary-button":"primary-button");
        action.setOnAction(event->shell.openLearningSession(section.getId(),!count.complete()));
        HBox row=new HBox(14,text,action);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("section-row");
        return row;
    }
}
