package com.tofudev.nori.controller.admin;

import com.tofudev.nori.dao.MonitoringDAO;
import com.tofudev.nori.dao.MonitoringDAO.*;
import com.tofudev.nori.service.*;
import com.tofudev.nori.util.NavigationUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class MonitoringController {
    @FXML
    private ScrollPane scroll;
    @FXML
    private VBox browse, rows, breakdown, detail, sections, notes, tasks;
    @FXML
    private HBox stats, adminActions;
    @FXML
    private ComboBox<Choice> groups, membership;
    @FXML
    private TextField search;
    @FXML
    private TextArea note, task;
    @FXML
    private DatePicker deadline;
    @FXML
    private CheckBox attention;
    @FXML
    private Button exportButton, activeButton;
    @FXML
    private Label message, heading, summary, studentName;
    private final MonitoringDAO dao = new MonitoringDAO();
    private final MonitoringService service = new MonitoringService();
    private List<Student> roster = List.of(), filtered = List.of();
    private Student selected;
    private Map<Long, StreakService.Stats> streaks = Map.of();
    private boolean admin;
    private String mode;

    // Set the monitoring mode, register filter listeners and load the student roster.
    public void start(String mode) {
        this.mode = mode;
        search.textProperty().addListener((o, old, value) -> filter());
        attention.selectedProperty().addListener((o, old, value) -> filter());
        groups.valueProperty().addListener((o, old, value) -> filter());
        refresh();
    }

    // Keep a node's visibility and managed layout state synchronized.
    private static void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    // Construct a styled label for display.
    private static Label label(String text, String style) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.getStyleClass().add(style);
        return l;
    }

    // Display a status or error message and scroll it into view.
    private void feedback(String text, boolean error) {
        message.setText(text);
        message.getStyleClass().removeAll("error-label", "learning-correct");
        message.getStyleClass().add(error ? "error-label" : "learning-correct");
        show(message, true);
        scroll.setVvalue(0);
    }

    @FunctionalInterface
    private interface Action {
        // Execute the action and keep failures within the current screen.
        void run() throws SQLException, IOException;
    }

    // Execute a monitoring action and display validation or database failures.
    private void run(Action action) {
        show(message, false);
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            feedback(e.getMessage(), true);
        } catch (IllegalStateException e) {
            clearViews();
            feedback(e.getMessage() + " Reopen this page.", true);
        } catch (SQLException e) {
            clearViews();
            feedback(
                    "Could not load or save monitoring data. Check the connection and script 15, then reopen this page.",
                    true);
        } catch (IOException e) {
            feedback("Could not write the report. Choose a writable location.", true);
        }
    }

    // Clear stale monitoring data when access or loading fails.
    private void clearViews() {
        show(browse, false);
        show(detail, false);
        rows.getChildren().clear();
        sections.getChildren().clear();
        notes.getChildren().clear();
        tasks.getChildren().clear();
        roster = List.of();
        filtered = List.of();
        selected = null;
    }

    // Clear the search and attention filters and restore the default class.
    @FXML
    private void resetFilters() {
        search.clear();
        attention.setSelected(false);
        groups.getSelectionModel().selectFirst();
    }

    // Reload authorized students, class choices and study activity.
    @FXML
    private void refresh() {
        run(() -> {
            Choice previous = groups.getValue();
            clearViews();
            admin = dao.admin();
            var classes = dao.classes();
            var options = new ArrayList<Choice>();
            options.add(new Choice(-1, "All visible students"));
            if (admin)
                options.add(new Choice(0, "Unassigned"));
            options.addAll(classes);
            groups.getItems().setAll(options);
            groups.setValue(options.contains(previous) ? previous : options.getFirst());
            membership.getItems().setAll(options.subList(1, options.size()));
            var calendars = dao.calendars();
            var date = DailyPlanService.today();
            streaks = new HashMap<>();
            calendars.forEach((id, dates) -> streaks.put(id, StreakService.calculate(dates, date)));
            roster = dao.roster().stream().filter(s -> streaks.containsKey(s.id())).toList();
            filter();
            show(browse, true);
            scroll.setVvalue(0);
        });
    }

    // Add a styled metric card to the overview.
    private void stat(String name, String value, String color) {
        VBox box = new VBox(5, label(name, "stat-caption"), label(value, "stat-value"));
        box.getStyleClass().addAll("studyboard-card", color);
        box.setPrefWidth(190);
        box.setMinWidth(0);
        HBox.setHgrow(box, Priority.ALWAYS);
        stats.getChildren().add(box);
    }

    // Format a percentage or show a placeholder when no attempts exist.
    private static String ratio(long done, long total) {
        return total == 0 ? "—" : Math.round(100.0 * done / total) + "%";
    }

    // Apply class, text and attention filters and rebuild dashboard summaries.
    private void filter() {
        if (groups.getValue() == null)
            return;
        LocalDate today = DailyPlanService.today();
        filtered = MonitoringService.filter(roster, groups.getValue().id(), search.getText(), attention.isSelected(),
                today);
        stats.getChildren().clear();
        breakdown.getChildren().clear();
        rows.getChildren().clear();
        long flagged = filtered.stream().filter(s -> !s.flags(today).isEmpty()).count();
        long recent = filtered.stream().filter(s -> s.lastDay() != null && !s.lastDay().isBefore(today.minusDays(6)))
                .count();
        int submitted = filtered.stream().mapToInt(Student::attempts).sum();
        int passed = filtered.stream().mapToInt(Student::passed).sum();
        stat("Students", "" + filtered.size(), "mint-panel");
        stat("Studied in 7 days", "" + recent, "lavender-panel");
        stat("Pass rate", ratio(passed, submitted), "mint-panel");
        stat("Needs attention", "" + flagged, "peach-panel");
        if (mode.equals("Analytics") || mode.equals("Dashboard Overview")) {
            var courses = filtered.stream()
                    .collect(Collectors.groupingBy(Student::course, TreeMap::new, Collectors.toList()));
            for (var entry : courses.entrySet()) {
                var data = entry.getValue();
                int done = data.stream().mapToInt(Student::done).sum(),
                        total = data.stream().mapToInt(Student::total).sum();
                ProgressBar bar = new ProgressBar(total == 0 ? 0 : done / (double) total);
                bar.setMaxWidth(Double.MAX_VALUE);
                bar.getStyleClass().add("learning-progress");
                String line = entry.getKey() + "  ·  " + data.size() + " students  ·  " + done + " / " + total
                        + " published required cards";
                breakdown.getChildren().add(new VBox(6, label(line, "muted-text"), bar));
            }
            breakdown.getChildren().add(label(
                    passed + " / " + submitted + " submitted assessments passed across all courses", "muted-text"));
        }
        if (mode.equals("Analytics")) {
            breakdown.getChildren().add(label("Active students by day", "learning-heading"));
            HBox week = new HBox(8);
            for (int i = 6; i >= 0; i--) {
                LocalDate day = today.minusDays(i);
                long count = filtered.stream().filter(s -> streaks.get(s.id()).days().contains(day)).count();
                var bar = new ProgressBar(filtered.isEmpty() ? 0 : count / (double) filtered.size());
                bar.getStyleClass().add("learning-progress");
                bar.setMaxWidth(Double.MAX_VALUE);
                VBox column = new VBox(4,
                        label(day.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM")), "muted-text"), bar,
                        label(count + " / " + filtered.size(), "muted-text"));
                column.setMinWidth(0);
                HBox.setHgrow(column, Priority.ALWAYS);
                week.getChildren().add(column);
            }
            breakdown.getChildren().add(week);
            breakdown.getChildren().add(label("Attention indicators", "learning-heading"));
            breakdown.getChildren().add(label(
                    "No study yet or last active 7+ days ago, two failed attempts without a pass in one lesson, or repeated mistakes with the latest answer still incorrect. Disabled and onboarding-pending accounts are also shown.",
                    "muted-text"));
            for (var entry : filtered.stream()
                    .collect(Collectors.groupingBy(Student::group, TreeMap::new, Collectors.toList())).entrySet()) {
                var data = entry.getValue();
                long count = data.stream().filter(s -> !s.flags(today).isBlank()).count();
                breakdown.getChildren()
                        .add(label(entry.getKey() + "  ·  " + count + " / " + data.size() + " need attention",
                                "learning-heading"));
            }
        }
        heading.setText((mode.equals("Reports") ? "CSV report preview" : "Student activity") + "  ·  " + filtered.size()
                + " of " + roster.size());
        exportButton.setDisable(filtered.isEmpty());
        if (filtered.isEmpty())
            rows.getChildren().add(label(roster.isEmpty() ? "No students in your scope. Check class assignments."
                    : "No students match these filters.", "muted-text"));
        for (Student s : filtered) {
            VBox info = new VBox(4, label(s.name() + "  ·  @" + s.username() + "  ·  " + s.group(), "learning-heading"),
                    label(s.course() + "  ·  " + s.progress() + "  ·  " + s.passed() + " / " + s.attempts()
                            + " assessments passed", "muted-text"),
                    label("Last study  " + Objects.toString(s.lastDay(), "No activity"), "muted-text"));
            if (mode.equals("Students")) {
                var streak = streaks.get(s.id());
                info.getChildren().add(label("Streak " + streak.currentLabel() + "  ·  Best " + streak.longest()
                        + "  ·  " + streak.total() + " study days", "muted-text"));
            }
            if (!s.flags(today).isEmpty())
                info.getChildren().add(label(s.flags(today), "attention-text"));
            info.setMinWidth(0);
            HBox.setHgrow(info, Priority.ALWAYS);
            Button button = new Button("View student");
            button.getStyleClass().add("secondary-button");
            button.setOnAction(e -> open(s));
            HBox row = new HBox(12, info, button);
            row.getStyleClass().add("section-row");
            row.setAlignment(Pos.CENTER_LEFT);
            if (!s.flags(today).isEmpty())
                row.getStyleClass().add("attention-row");
            rows.getChildren().add(row);
        }
    }

    // Build an expandable group of monitoring details.
    private TitledPane section(String title, List<String> lines) {
        VBox box = new VBox(8);
        for (String line : lines)
            box.getChildren().add(label(line, "muted-text"));
        if (lines.isEmpty())
            box.getChildren().add(label("No records yet.", "muted-text"));
        var pane = new TitledPane(title, box);
        pane.setExpanded(false);
        return pane;
    }

    // Load the selected student's detailed progress and staff actions.
    private void open(Student student) {
        run(() -> {
            selected = student;
            var d = service.detail(student.id());
            studentName.setText(student.name() + "  ·  @" + student.username() + "  ·  " + student.group());
            summary.setText(d.overview());
            show(adminActions, admin);
            membership.setValue(membership.getItems().stream()
                    .filter(c -> c.id() == Objects.requireNonNullElse(student.classId(), 0L)).findFirst().orElse(null));
            activeButton.setText(student.active() ? "Disable account" : "Enable account");
            List<String> history = new ArrayList<>();
            for (var attempt : d.attempts()) {
                history.add(attempt.title() + "  ·  " + attempt.date() + "  ·  "
                        + (attempt.score() == null ? "In progress" : attempt.score() + " / 15"));
                history.addAll(attempt.mistakes());
            }
            sections.getChildren().setAll(section("Roadmap", d.roadmap()), section("Daily activity", d.activity()),
                    section("Assessments and incorrect answers", history),
                    section("Practice weaknesses", d.weaknesses()));
            note.clear();
            task.clear();
            deadline.setValue(null);
            renderNotes(d.notes());
            renderTasks(d.tasks());
            show(browse, false);
            show(detail, true);
            scroll.setVvalue(0);
        });
    }

    // Display saved notes for the current student.
    private void renderNotes(List<String> saved) {
        notes.getChildren().clear();
        for (String line : saved)
            notes.getChildren().add(label(line, "muted-text"));
    }

    // Display assigned tasks and available staff actions.
    private void renderTasks(List<MonitoringDAO.Task> saved) {
        tasks.getChildren().clear();
        for (var item : saved) {
            var text = label(item.body() + (item.due() == null ? "" : "  ·  Due " + item.due())
                    + (item.done() ? "  ·  Completed" : "  ·  Pending"), "muted-text");
            text.setMinWidth(0);
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox row = new HBox(8, text);
            if (!item.done()) {
                Button cancel = new Button("Withdraw");
                cancel.getStyleClass().add("secondary-button");
                cancel.setOnAction(e -> run(() -> {
                    dao.cancel(selected.id(), item.id());
                    renderTasks(dao.assigned(selected.id()));
                }));
                row.getChildren().add(cancel);
            }
            tasks.getChildren().add(row);
        }
    }

    // Validate and save the teacher's note.
    @FXML
    private void addNote() {
        run(() -> {
            dao.note(selected.id(), note.getText());
            note.clear();
            renderNotes(dao.notes(selected.id()));
        });
    }

    // Clear the optional teacher task due date.
    @FXML
    private void clearDate() {
        deadline.setValue(null);
    }

    // Submit a teacher task for the selected student.
    @FXML
    private void assign() {
        run(() -> {
            dao.assign(selected.id(), task.getText(), deadline.getValue());
            task.clear();
            clearDate();
            renderTasks(dao.assigned(selected.id()));
        });
    }

    // Move the selected student to the chosen class.
    @FXML
    private void move() {
        run(() -> {
            var choice = membership.getValue();
            if (choice == null)
                throw new IllegalArgumentException("Select a class.");
            dao.moveStudent(selected.id(), choice.id() == 0 ? null : choice.id());
            refresh();
        });
    }

    // Change account availability after confirmation.
    @FXML
    private void toggleActive() {
        Alert alert = NavigationUtil.alert(Alert.AlertType.CONFIRMATION,
                activeButton.getText() + " for @" + selected.username() + "?");
        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
            run(() -> {
                dao.setActive(selected.id(), !selected.active());
                refresh();
            });
    }

    // Export the filtered student roster as CSV.
    @FXML
    private void exportRows() {
        export(filtered);
    }

    // Export the selected student's monitoring details.
    @FXML
    private void exportStudent() {
        export(List.of(selected));
    }

    // Choose an export destination, write the report and audit the operation.
    private void export(List<Student> requested) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save student progress");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        chooser.setInitialFileName("Nori-progress-" + DailyPlanService.today() + ".csv");
        var file = chooser.showSaveDialog(scroll.getScene().getWindow());
        if (file == null)
            return;
        run(() -> {
            var ids = requested.stream().map(Student::id).collect(Collectors.toSet());
            Files.writeString(file.toPath(), service.export(ids));
            feedback("Saved " + ids.size() + " student records to " + file.getName(), false);
        });
    }
}
