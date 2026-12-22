package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.service.LessonImport;
import com.tofudev.nori.service.LessonImport.*;
import com.tofudev.nori.util.SessionManager;

import java.sql.*;
import java.util.*;

public class CurriculumDAO {
    public record Slot(long id, String label, String title, boolean published, int n5Lesson) {
        // Return the short display label used by JavaFX controls.
        public String toString() {
            return label + "   ·   " + title + (published ? "   ·   Published" : "   ·   Draft");
        }
    }

    public record Revision(long id, String title, String source, String saved) {
        // Return the short display label used by JavaFX controls.
        public String toString() {
            return "#" + id + "   " + saved + "   " + title;
        }
    }

    public record Entry(long id, Question question, boolean enabled) {
        // Return the short display label used by JavaFX controls.
        public String toString() {
            return (enabled ? "" : "Disabled   ") + question.prompt();
        }
    }

    public record Detail(List<Revision> revisions, List<Entry> bank, int valid, String outline) {
        // Return the latest saved revision identifier.
        public long latest() {
            return revisions.isEmpty() ? 0 : revisions.getFirst().id();
        }
    }

    private interface Work<T> {
        // Execute the action and keep failures within the current screen.
        T run(Connection db, long actor) throws SQLException;
    }

    // Verify the system administrator and commit or roll back the entire database operation.
    private <T> T admin(boolean write, Work<T> action) throws SQLException {
        if (!SessionManager.hasRole(UserRole.STAFF))
            throw new IllegalStateException("Staff sign-in required.");
        long actor = SessionManager.getCurrentUser().getId();
        try (var db = DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                if (number(db, "SELECT id FROM accounts WHERE id=? AND active AND role='STAFF' AND is_system_admin"
                        + (write ? " FOR UPDATE" : ""), actor) == 0)
                    throw new IllegalStateException("System administrator access required.");
                T result = action.run(db, actor);
                db.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                db.rollback();
                throw e;
            }
        }
    }

    // Bind supplied values to the prepared statement in parameter order.
    private static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++)
            ps.setObject(i + 1, args[i]);
    }

    // Read a single numeric result, using zero when no row exists.
    private static long number(Connection db, String sql, Object... args) throws SQLException {
        try (var ps = db.prepareStatement(sql)) {
            bind(ps, args);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    // Insert a row and return its generated primary key.
    private static long insert(Connection db, String sql, Object... args) throws SQLException {
        try (var ps = db.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, args);
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next())
                    throw new SQLException("Missing generated key.");
                return keys.getLong(1);
            }
        }
    }

    // Execute a parameterized database change.
    private static void execute(Connection db, String sql, Object... args) throws SQLException {
        try (var ps = db.prepareStatement(sql)) {
            bind(ps, args);
            ps.executeUpdate();
        }
    }

    // List lesson slots from selectable courses for curriculum editing.
    public List<Slot> slots() throws SQLException {
        return admin(false, (db, actor) -> {
            List<Slot> result = new ArrayList<>();
            try (var ps = db.prepareStatement("""
                    SELECT l.id,c.code,l.lesson_number,l.title,l.published FROM lessons l
                    JOIN courses c ON c.id=l.course_id WHERE c.selectable ORDER BY c.code,l.lesson_number
                    """); var rs = ps.executeQuery()) {
                while (rs.next())
                    result.add(new Slot(rs.getLong(1), rs.getString(2) + "  " + rs.getInt(3), rs.getString(4),
                            rs.getBoolean(5), "N5".equals(rs.getString(2)) ? rs.getInt(3) : 0));
            }
            return result;
        });
    }

    public record ReleaseReport(String summary, List<String> problems) {
    }

    // Run read-only release checks under administrator authorization.
    public ReleaseReport checkRelease() throws SQLException {
        return admin(false, (db, actor) -> new CourseReleaseCheck().run(db));
    }

    // Read assessment questions, choices, answers and enabled flags for a lesson.
    static List<Entry> bank(Connection db, long lesson) throws SQLException {
        List<Entry> entries = new ArrayList<>();
        try (var ps = db.prepareStatement(
                """
                        SELECT id,prompt,option_a,option_b,option_c,option_d,correct_no,COALESCE(explanation,''),
                               COALESCE(passage,''),COALESCE(audio_path,''),COALESCE(transcript,''),COALESCE(translation,''),enabled
                        FROM lesson_assessment_bank WHERE lesson_id=? ORDER BY id
                        """)) {
            ps.setLong(1, lesson);
            try (var r = ps.executeQuery()) {
                while (r.next())
                    entries.add(new Entry(r.getLong(1), new Question(r.getString(2),
                            List.of(r.getString(3), r.getString(4), r.getString(5), r.getString(6)), r.getInt(7),
                            r.getString(8), r.getString(9), r.getString(10), r.getString(11), r.getString(12)),
                            r.getBoolean(13)));
            }
        }
        return entries;
    }

    // Load saved revisions, assessment availability and the published section outline.
    public Detail detail(long lesson) throws SQLException {
        return admin(false, (db, actor) -> {
            List<Revision> revisions = new ArrayList<>();
            try (var ps = db.prepareStatement(
                    "SELECT id,title,source_text,saved_at FROM lesson_revisions WHERE lesson_id=? ORDER BY id DESC")) {
                ps.setLong(1, lesson);
                try (var rs = ps.executeQuery()) {
                    while (rs.next())
                        revisions.add(new Revision(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)));
                }
            }
            StringBuilder outline = new StringBuilder();
            try (var ps = db.prepareStatement(
                    """
                            SELECT s.title,a.activity_type,COUNT(k.id) FROM sections s JOIN activities a ON a.section_id=s.id
                            LEFT JOIN cards k ON k.activity_id=a.id WHERE s.lesson_id=?
                            GROUP BY s.id,s.sort_order,s.title,a.id,a.sort_order,a.activity_type ORDER BY s.sort_order,a.sort_order
                            """)) {
                ps.setLong(1, lesson);
                try (var rs = ps.executeQuery()) {
                    while (rs.next())
                        outline.append(rs.getString(1)).append("   ·   ").append(rs.getString(2)).append("   ")
                                .append(rs.getInt(3)).append("\n");
                }
            }
            return new Detail(revisions, bank(db, lesson), new LessonAssessmentDAO().validCount(db, lesson),
                    outline.toString());
        });
    }

    // Lock the lesson row and report whether it has already been published.
    private boolean lock(Connection db, long lesson) throws SQLException {
        long status = number(db,
                "SELECT 1+l.published FROM lessons l JOIN courses c ON c.id=l.course_id WHERE l.id=? AND c.selectable FOR UPDATE",
                lesson);
        if (status == 0)
            throw new IllegalStateException("Lesson unavailable.");
        return status == 2;
    }

    // Reject changes to published lessons, occupied slots or stale revisions.
    private void draft(Connection db, long lesson, long latest) throws SQLException {
        if (lock(db, lesson) || number(db, "SELECT COUNT(*) FROM sections WHERE lesson_id=?", lesson) > 0)
            throw new IllegalStateException("Only empty, unpublished slots can receive new lessons.");
        if (number(db, "SELECT MAX(id) FROM lesson_revisions WHERE lesson_id=?", lesson) != latest)
            throw new IllegalStateException("A newer revision exists. Reopen Curriculum.");
    }

    // Validate and save a new editable lesson revision.
    public void save(long lesson, long latest, String title, String source) throws SQLException {
        if (title.isBlank() || title.length() > 150)
            throw new IllegalArgumentException("Enter a lesson title up to 150 characters.");
        LessonImport.parse(source, false);
        admin(true, (db, actor) -> {
            draft(db, lesson, latest);
            execute(db, "INSERT INTO lesson_revisions(lesson_id,staff_id,title,source_text) VALUES(?,?,?,?)", lesson,
                    actor, title.strip(), source);
            return null;
        });
    }

    // Ensure a lesson has enough valid enabled questions to support assessments.
    private void requireBank(Connection db, long lesson) throws SQLException {
        if (new LessonAssessmentDAO().validCount(db, lesson) < LessonAssessmentDAO.MIN_BANK)
            throw new IllegalStateException("A published lesson needs at least 30 enabled, valid questions.");
    }

    // Publish a reviewed revision and its cards atomically after checking the bank.
    public void publish(long lesson, long latest, List<Entry> reviewed) throws SQLException {
        admin(true, (db, actor) -> {
            draft(db, lesson, latest);
            requireBank(db, lesson);
            // Ensure the question bank has not changed since the administrator reviewed it.
            if (!bank(db, lesson).equals(reviewed))
                throw new IllegalStateException("Question bank changed. Reopen and review.");
            try (var ps = db
                    .prepareStatement("SELECT title,source_text FROM lesson_revisions WHERE lesson_id=? AND id=?")) {
                bind(ps, lesson, latest);
                try (var rs = ps.executeQuery()) {
                    if (!rs.next())
                        throw new IllegalStateException("Save a draft first.");
                    var content = LessonImport.parse(rs.getString(2), false);
                    Map<String, List<Pair>> groups = new LinkedHashMap<>();
                    for (var p : content.pairs())
                        groups.computeIfAbsent(p.section(), key -> new ArrayList<>()).add(p);
                    int order = 0;
                    for (var group : groups.values())
                        section(db, lesson, ++order, group);
                    execute(db, "UPDATE lessons SET title=?,published=TRUE WHERE id=?", rs.getString(1), lesson);
                    execute(db, "UPDATE lesson_revisions SET published_at=CURRENT_TIMESTAMP WHERE id=?", latest);
                    execute(db, "INSERT INTO staff_audit(staff_id,event_name) VALUES(?,?)", actor,
                            "PUBLISH_LESSON_" + lesson);
                }
            }
            return null;
        });
    }

    // Create a study activity and paired practice cards from a group of imported rows.
    private void section(Connection db, long lesson, int order, List<Pair> rows) throws SQLException {
        Pair first = rows.getFirst();
        String sql = "INSERT INTO sections(lesson_id,section_type,title,sort_order) VALUES(?,?,?,?)";
        long section;
        try {
            section = insert(db, sql, lesson, first.type(), first.section(), order);
        } catch (SQLException e) {
            // Older MySQL installations only allow GRAMMER in the section type check.
            if (!first.type().equals("GRAMMAR") || e.getErrorCode() != 3819)
                throw e;
            section = insert(db, sql, lesson, "GRAMMER", first.section(), order);
        }
        String activity = "INSERT INTO activities(section_id,activity_type,title,estimated_minutes,sort_order) VALUES(?,?,?,?,?)";
        long study = insert(db, activity, section, "STUDY", "Study", rows.size(), 1);
        long practice = insert(db, activity, section, "PRACTICE", "Practice", rows.size(), 2);
        String content = switch (first.type()) {
        case "KANA" -> "kana_content(card_id,character_text,reading,example_word)";
        case "VOCABULARY" -> "vocabulary_content(card_id,word,reading,meaning)";
        case "GRAMMAR" -> "grammar_content(card_id,pattern_text,meaning,formation)";
        case "KANJI" -> "kanji_content(card_id,character_text,meanings,onyomi)";
        case "READING" -> "reading_content(card_id,passage,translation,reading_support)";
        case "LISTENING" -> "listening_content(card_id,audio_path,transcript,translation)";
        default -> throw new IllegalArgumentException("Unsupported section.");
        };
        String card = "INSERT INTO cards(activity_id,title,estimated_minutes,sort_order) VALUES(?,?,1,?)";
        int position = 0;
        for (Pair pair : rows) {
            var f = pair.fields();
            var q = pair.practice();
            String title = f.getFirst().codePointCount(0, f.getFirst().length()) > 150 ? pair.section() : f.getFirst();
            if (pair.type().equals("READING") && f.getFirst().contains("\n")) {
                String heading = f.getFirst().lines().findFirst().orElse("");
                if (!heading.isBlank() && heading.length() <= 150)
                    title = heading;
            }
            if (pair.type().equals("LISTENING")) {
                title = f.getFirst().startsWith("/audio/n5/Kaiwa/") ? "Kaiwa · Conversation" : "Listening " + position;
            }
            long target = insert(db, card, study, title, ++position);
            if (pair.type().equals("KANJI") && f.size() > 3) {
                execute(db,
                        "INSERT INTO kanji_content(card_id,character_text,meanings,onyomi,kunyomi) VALUES(?,?,?,?,?)",
                        target, f.get(0), f.get(1), f.get(2), f.get(3));
                for (int i = 4, orderNo = 1; i < f.size(); i += 3) {
                    execute(db,
                            "INSERT INTO card_examples(card_id,japanese_text,reading,english_text,sort_order) VALUES(?,?,?,?,?)",
                            target, f.get(i), f.get(i + 1), f.get(i + 2), orderNo++);
                }
            } else {
                execute(db, "INSERT INTO " + content + " VALUES(?,?,?,?)", target, f.get(0), f.get(1), f.get(2));
            }
            long id = insert(db, card, practice, "Practice " + position, position);
            execute(db,
                    "INSERT INTO practice_questions(card_id,target_learning_card_id,question_text,explanation) VALUES(?,?,?,?)",
                    id, target, q.prompt(), q.explanation());
            for (int i = 0; i < 4; i++)
                execute(db, "INSERT INTO practice_options(practice_card_id,option_text,is_correct) VALUES(?,?,?)", id,
                        q.choices().get(i), q.key() == i + 1);
        }
    }

    // Add or update bank questions while preserving prior attempts and recording changes.
    public void changeBank(long lesson, Entry original, String source, boolean enabled) throws SQLException {
        // Validate the entire import before starting any database writes.
        var questions = LessonImport.parse(source, true).bank();
        if (original != null && questions.size() != 1)
            throw new IllegalArgumentException("Edit one question at a time.");
        admin(true, (db, actor) -> {
            boolean published = lock(db, lesson);
            var existing = bank(db, lesson);
            if (original != null && !existing.contains(original))
                throw new IllegalStateException("Question changed. Reopen Question Bank.");
            Set<String> prompts = new HashSet<>();
            for (var row : existing)
                if (!row.equals(original))
                    prompts.add(row.question().prompt().strip());
            for (var q : questions) {
                if (!prompts.add(q.prompt()) && (original == null || !original.question().prompt().equals(q.prompt())))
                    throw new IllegalArgumentException("This prompt already exists in this lesson • " + q.prompt());
                var c = q.choices();
                long id;
                if (original == null) {
                    id = insert(db,
                            """
                                    INSERT INTO lesson_assessment_bank(lesson_id,prompt,option_a,option_b,option_c,option_d,correct_no,
                                    explanation,passage,audio_path,transcript,translation,enabled) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)
                                    """,
                            lesson, q.prompt(), c.get(0), c.get(1), c.get(2), c.get(3), q.key(), q.explanation(),
                            q.passage(), q.audio(), q.transcript(), q.translation(), enabled);
                } else {
                    id = original.id();
                    execute(db,
                            """
                                    UPDATE lesson_assessment_bank SET prompt=?,option_a=?,option_b=?,option_c=?,option_d=?,correct_no=?,
                                    explanation=?,passage=?,audio_path=?,transcript=?,translation=?,enabled=? WHERE id=? AND lesson_id=?
                                    """,
                            q.prompt(), c.get(0), c.get(1), c.get(2), c.get(3), q.key(), q.explanation(), q.passage(),
                            q.audio(), q.transcript(), q.translation(), enabled, id, lesson);
                }
                execute(db,
                        "INSERT INTO bank_changes(question_id,staff_id,previous_text,previous_enabled) VALUES(?,?,?,?)",
                        id, actor, original == null ? null : original.question().line(),
                        original == null ? null : original.enabled());
            }
            if (published)
                requireBank(db, lesson);
            return null;
        });
    }

    public record Teacher(long id, String name, boolean active) {
        // Return the short display label used by JavaFX controls.
        public String toString() {
            return name + (active ? "   ·   Active" : "   ·   Disabled");
        }
    }

    // List non-system staff accounts for administration.
    public List<Teacher> teachers() throws SQLException {
        return admin(false, (db, actor) -> {
            List<Teacher> list = new ArrayList<>();
            try (var ps = db.prepareStatement(
                    "SELECT id,display_name,username,active FROM accounts WHERE role='STAFF' AND NOT is_system_admin ORDER BY username");
                    var rs = ps.executeQuery()) {
                while (rs.next())
                    list.add(new Teacher(rs.getLong(1), rs.getString(2) + "  @" + rs.getString(3), rs.getBoolean(4)));
            }
            return list;
        });
    }

    // Change teacher availability and audit the action.
    public void toggle(Teacher teacher) throws SQLException {
        admin(true, (db, actor) -> {
            try (var ps = db.prepareStatement(
                    "UPDATE accounts SET active=? WHERE id=? AND active=? AND role='STAFF' AND NOT is_system_admin")) {
                bind(ps, !teacher.active(), teacher.id(), teacher.active());
                if (ps.executeUpdate() != 1)
                    throw new IllegalStateException("Teacher unavailable. Reload Settings.");
            }
            execute(db, "INSERT INTO staff_audit(staff_id,event_name,target_id) VALUES(?,?,?)", actor,
                    teacher.active() ? "DISABLE_STAFF" : "ENABLE_STAFF", teacher.id());
            return null;
        });
    }
}
