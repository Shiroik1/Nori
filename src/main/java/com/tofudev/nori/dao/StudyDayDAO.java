package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class StudyDayDAO {
    // DATETIME values follow the same Myanmar calendar as the daily planner.
    private static final String DAYS = """
        SELECT DATE(p.completed_at) AS study_day FROM student_card_progress p
          JOIN cards c ON c.id=p.card_id JOIN activities a ON a.id=c.activity_id
          WHERE p.student_id=? AND a.activity_type='STUDY'
        UNION SELECT DATE(attempted_at) FROM practice_attempts WHERE student_id=?
        UNION SELECT DATE(submitted_at) FROM fundamentals_attempts
          WHERE student_id=? AND submitted_at IS NOT NULL AND score IS NOT NULL
        UNION SELECT DATE(r.reviewed_at) FROM flashcard_reviews r
          JOIN flashcards f ON f.id=r.flashcard_id WHERE f.student_id=?
        """;

    public Set<LocalDate> studyDays(long student) throws SQLException {
        Set<LocalDate> result=new TreeSet<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(DAYS)) {
            for(int i=1;i<=4;i++) ps.setLong(i,student);
            try(var rs=ps.executeQuery()) {
                while(rs.next()) result.add(rs.getObject(1,LocalDate.class));
            }
        }
        return result;
    }

    public Map<Long,String> students() throws SQLException {
        Map<Long,String> names=new LinkedHashMap<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(
                "SELECT id,display_name,username FROM accounts WHERE role='STUDENT' ORDER BY display_name,id");
            var rs=ps.executeQuery()) {
            while(rs.next()) names.put(rs.getLong(1),rs.getString(2)+" (@"+rs.getString(3)+")");
        }
        return names;
    }
}
