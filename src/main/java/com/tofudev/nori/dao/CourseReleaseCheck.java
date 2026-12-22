package com.tofudev.nori.dao;

import com.tofudev.nori.service.*;
import java.sql.*;
import java.util.*;

// Read the student-facing rows and this client's resources in one curriculum review.
final class CourseReleaseCheck {
    private final Set<String> problems = new LinkedHashSet<>();
    private final Set<String> resources = new HashSet<>();
    private int study, practice, questions, published;
    private String lesson;

    // Check both released courses and return totals plus actionable findings.
    CurriculumDAO.ReleaseReport run(Connection db) throws SQLException {
        checkCourse(db, "FUNDAMENTALS", 3);
        checkCourse(db, "N5", 25);
        String summary = published + " / 28 published   ·   " + study + " study cards   ·   " + practice
                + " practice cards   ·   " + questions + " valid questions   ·   " + resources.size() + " media files";
        return new CurriculumDAO.ReleaseReport(summary, List.copyOf(problems));
    }

    // Verify expected lesson numbers, publication and local media for one course.
    private void checkCourse(Connection db, String code, int expected) throws SQLException {
        var seen = new HashSet<Integer>();
        try (var ps = db.prepareStatement("""
                SELECT l.id,l.lesson_number,l.published,c.selectable,l.title
                FROM courses c JOIN lessons l ON l.course_id=c.id
                WHERE c.code=? ORDER BY l.lesson_number
                """)) {
            ps.setString(1, code);
            try (var r = ps.executeQuery()) {
                while (r.next()) {
                    int n = r.getInt("lesson_number");
                    lesson = code + " " + n;
                    if (n < 1 || n > expected || !seen.add(n)) {
                        flag("Unexpected lesson number");
                        continue;
                    }
                    if (!r.getBoolean("selectable"))
                        flag("Course is unavailable");
                    if (r.getString("title").isBlank())
                        flag("Missing lesson title");
                    if (!r.getBoolean("published"))
                        flag("Unpublished lesson");
                    else
                        published++;
                    boolean n5 = code.equals("N5");
                    long id = r.getLong("id");
                    checkCards(db, id, n5);
                    checkBank(db, id);
                    if (n5) {
                        media(N5Kaiwa.lesson(n).audio());
                        for (var p : N5Listening.lesson(n))
                            media(p.audio());
                        for (var d : N5Mondai.lesson(n)) {
                            media(d.question().audio());
                            if (!d.image().isEmpty())
                                media(d.image());
                        }
                    }
                }
            }
        }
        for (int n = 1; n <= expected; n++)
            if (!seen.contains(n))
                problems.add(code + " " + n + " · Missing lesson slot");
    }

    // Attach the current lesson identifier to a detected issue.
    private void flag(String message) {
        problems.add(lesson + " · " + message);
    }

    // Verify that the referenced classpath file exists and count it once.
    private void media(String path) {
        if (path == null || path.isBlank()) {
            flag("Missing recording path");
            return;
        }
        String name = path.startsWith("/") ? path : "/" + path;
        if (CourseReleaseCheck.class.getResource(name) == null)
            flag("Missing file " + name);
        else
            resources.add(name);
    }

    // Validate enabled assessment prompts, options, keys and audio.
    private void checkBank(Connection db, long id) throws SQLException {
        var prompts = new HashSet<String>();
        int valid = 0;
        for (var entry : CurriculumDAO.bank(db, id)) {
            if (!entry.enabled())
                continue;
            var q = entry.question();
            // MySQL's default collation can equate different kana scripts.
            if (!prompts.add(q.prompt().strip())) {
                flag("Duplicate assessment prompt #" + entry.id());
                continue;
            }
            if (!q.audio().isBlank())
                media(q.audio());
            try {
                LessonImport.parse(q.line().replace('\n', ' ').replace('\r', ' '), true);
                valid++;
            } catch (IllegalArgumentException e) {
                flag("Question #" + entry.id() + " · " + e.getMessage());
            }
        }
        questions += valid;
        if (valid < LessonAssessmentDAO.MIN_BANK)
            flag("Only " + valid + " valid enabled questions. Requires " + LessonAssessmentDAO.MIN_BANK + ".");
    }

    // Verify study content and its linked practice questions and answer keys.
    private void checkCards(Connection db, long id, boolean n5) throws SQLException {
        var missing = new TreeSet<>(
                n5 ? List.of("VOCABULARY", "GRAMMAR", "KANJI", "READING", "LISTENING") : List.of("KANA"));
        var sources = new HashSet<Long>();
        var targets = new HashSet<Long>();
        try (var ps = db.prepareStatement(CARDS)) {
            ps.setLong(1, id);
            try (var r = ps.executeQuery()) {
                while (r.next()) {
                    String type = r.getString("section_type");
                    if ("GRAMMER".equals(type))
                        type = "GRAMMAR";
                    long card = r.getLong("card");
                    if (card == 0) {
                        flag("Empty section or activity · " + r.getString("title"));
                        continue;
                    }
                    if ("STUDY".equals(r.getString("activity_type"))) {
                        study++;
                        missing.remove(type);
                        sources.add(card);
                        if (!r.getBoolean("complete"))
                            flag("Incomplete " + type + " card #" + card);
                        String path = r.getString("audio");
                        if ("LISTENING".equals(type)) {
                            path = N5Listening.resolveAudio(path, r.getString("transcript"));
                            if (N5Listening.VOICE.equals(path))
                                flag("System voice only on listening card #" + card);
                            else
                                media(path);
                        } else if (path != null && !path.isBlank())
                            media(path);
                    } else {
                        practice++;
                        long target = r.getLong("target_learning_card_id");
                        if (target == 0 || r.getLong("source_section") != r.getLong("section_id")
                                || !"STUDY".equals(r.getString("source_type")))
                            flag("Invalid study link on practice card #" + card);
                        else
                            targets.add(target);
                        if (r.getString("question_text") == null || r.getString("question_text").isBlank()
                                || r.getInt("options") != 4 || r.getInt("distinct_options") != 4
                                || r.getInt("correct") != 1)
                            flag("Invalid practice question #" + card);
                    }
                }
            }
        }
        sources.removeAll(targets);
        if (!sources.isEmpty())
            flag("Study cards without practice · " + new TreeSet<>(sources));
        if (!missing.isEmpty())
            flag("Missing study sections · " + String.join(", ", missing));
    }

    private static final String CARDS = """
            SELECT s.id section_id,s.title,s.section_type,a.activity_type,k.id card,
              q.target_learning_card_id,q.question_text,b.section_id source_section,b.activity_type source_type,
              o.options,o.distinct_options,o.correct,COALESCE(l.audio_path,v.audio_path,h.audio_path) audio,l.transcript,
              CASE s.section_type
                WHEN 'KANA' THEN TRIM(h.character_text)<>'' AND TRIM(h.reading)<>''
                WHEN 'VOCABULARY' THEN TRIM(v.word)<>'' AND TRIM(v.reading)<>'' AND TRIM(v.meaning)<>''
                WHEN 'KANJI' THEN TRIM(j.character_text)<>'' AND TRIM(j.meanings)<>''
                WHEN 'READING' THEN TRIM(r.passage)<>'' AND TRIM(r.translation)<>''
                WHEN 'LISTENING' THEN TRIM(l.transcript)<>'' AND TRIM(l.translation)<>''
                ELSE s.section_type IN ('GRAMMAR','GRAMMER') AND TRIM(g.pattern_text)<>''
                  AND TRIM(g.meaning)<>'' AND TRIM(g.formation)<>''
              END complete
            FROM sections s
            LEFT JOIN activities a ON a.section_id=s.id AND a.activity_type IN ('STUDY','PRACTICE')
            LEFT JOIN cards k ON k.activity_id=a.id
            LEFT JOIN kana_content h ON h.card_id=k.id
            LEFT JOIN vocabulary_content v ON v.card_id=k.id
            LEFT JOIN kanji_content j ON j.card_id=k.id
            LEFT JOIN grammar_content g ON g.card_id=k.id
            LEFT JOIN reading_content r ON r.card_id=k.id
            LEFT JOIN listening_content l ON l.card_id=k.id
            LEFT JOIN practice_questions q ON q.card_id=k.id
            LEFT JOIN cards t ON t.id=q.target_learning_card_id
            LEFT JOIN activities b ON b.id=t.activity_id
            LEFT JOIN (SELECT practice_card_id,COUNT(*) options,SUM(is_correct) correct,
                       COUNT(DISTINCT CAST(NULLIF(TRIM(option_text),'') AS BINARY)) distinct_options
                       FROM practice_options GROUP BY practice_card_id) o ON o.practice_card_id=k.id
            WHERE s.lesson_id=? AND s.section_type<>'ASSESSMENT'
            ORDER BY s.sort_order,a.sort_order,k.sort_order
            """;
}
