package com.tofudev.nori.dao;

import com.tofudev.nori.database.DatabaseConnection;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;
import java.sql.*;
import java.time.*;
import java.util.*;

public class MonitoringDAO {
    public record Choice(long id,String name) {
        @Override public String toString() {return name;}
    }
    public record Student(long id,String username,String name,boolean active,Long classId,String group,
                          String course,int done,int total,int passed,int attempts,LocalDate lastDay,
                          boolean repeated,int weak,boolean onboarded) {
        public String flags(LocalDate today) {
            List<String> flags=new ArrayList<>();
            if(!active) flags.add("Disabled");
            if(!onboarded) flags.add("Onboarding pending");
            if(lastDay==null) flags.add("No study yet");
            else if(!lastDay.isAfter(today.minusDays(7))) flags.add("Inactive 7+ days");
            if(repeated) flags.add("Repeated assessment failures");
            if(weak>0) flags.add(weak+" recurring practice mistakes");
            return String.join(" · ",flags);
        }
        public String progress() {return total==0?"No published work":done+" / "+total+" required cards";}
    }
    public record Task(long id,String author,String body,LocalDate due,boolean done) {}
    public record Attempt(long id,String title,LocalDateTime date,Integer score,List<String> mistakes) {}

    private static final String ROSTER="""
        SELECT s.id,s.username,s.display_name,s.active,m.class_id,g.name,c.title,
          (SELECT COUNT(*) FROM cards k JOIN activities a ON a.id=k.activity_id JOIN sections x ON x.id=a.section_id
           JOIN lessons l ON l.id=x.lesson_id JOIN student_card_progress p ON p.card_id=k.id AND p.student_id=s.id
           WHERE l.course_id=c.id AND c.selectable AND l.published AND x.section_type<>'ASSESSMENT'
           AND x.is_required AND a.is_required AND k.is_required AND a.activity_type IN ('STUDY','PRACTICE')),
          (SELECT COUNT(*) FROM cards k JOIN activities a ON a.id=k.activity_id JOIN sections x ON x.id=a.section_id
           JOIN lessons l ON l.id=x.lesson_id WHERE l.course_id=c.id AND c.selectable AND l.published AND x.section_type<>'ASSESSMENT'
           AND x.is_required AND a.is_required AND k.is_required AND a.activity_type IN ('STUDY','PRACTICE')),
          (SELECT COUNT(*) FROM fundamentals_attempts f WHERE f.student_id=s.id AND f.score>=12),
          (SELECT COUNT(score) FROM fundamentals_attempts f WHERE f.student_id=s.id),
          (SELECT DATE(MAX(e.event_time)) FROM study_events e WHERE e.student_id=s.id),
          EXISTS(SELECT 1 FROM fundamentals_attempts f WHERE f.student_id=s.id AND f.score IS NOT NULL
                 GROUP BY f.lesson_id HAVING COUNT(*)>=2 AND MAX(f.score)<12),
          (SELECT COUNT(*) FROM practice_attempts t WHERE t.student_id=s.id AND NOT t.is_correct
              AND t.id=(SELECT MAX(z.id) FROM practice_attempts z WHERE z.student_id=t.student_id AND z.practice_card_id=t.practice_card_id)
              AND EXISTS(SELECT 1 FROM practice_attempts y WHERE y.student_id=t.student_id AND y.practice_card_id=t.practice_card_id
                       AND y.id<t.id AND NOT y.is_correct)),
          COALESCE(p.onboarding_completed,FALSE)
        FROM monitoring_scope m JOIN accounts s ON s.id=m.student_id
        LEFT JOIN study_classes g ON g.id=m.class_id LEFT JOIN student_profiles p ON p.student_id=s.id
        LEFT JOIN courses c ON c.id=p.selected_course_id WHERE m.staff_id=?
        """;

    private long actor() {
        if(!SessionManager.hasRole(UserRole.STAFF)) throw new IllegalStateException("Staff sign-in required.");
        return SessionManager.getCurrentUser().getId();
    }
    private static void bind(PreparedStatement ps,Object... values) throws SQLException {
        for(int i=0;i<values.length;i++) ps.setObject(i+1,values[i]);
    }
    private static boolean exists(Connection db,String sql,Object... values) throws SQLException {
        try(var ps=db.prepareStatement(sql)) {
            bind(ps,values);
            try(var rs=ps.executeQuery()) {return rs.next();}
        }
    }
    public boolean admin() throws SQLException {
        try(var db=DatabaseConnection.getConnection()) {
            return exists(db,"SELECT id FROM accounts WHERE id=? AND active AND role='STAFF' AND is_system_admin",actor());
        }
    }
    public void requireStudent(long student) throws SQLException {
        try(var db=DatabaseConnection.getConnection()) {check(db,actor(),student);}
    }
    private void check(Connection db,long staff,long student) throws SQLException {
        if(!exists(db,"SELECT 1 FROM monitoring_scope WHERE staff_id=? AND student_id=?",staff,student))
            throw new IllegalStateException("This student is outside your assigned classes.");
    }
    public List<Student> roster() throws SQLException {
        List<Student> rows=new ArrayList<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(ROSTER+" ORDER BY s.display_name,s.id")) {
            ps.setLong(1,actor());
            try(var r=ps.executeQuery()) {
                while(r.next()) rows.add(new Student(r.getLong(1),r.getString(2),r.getString(3),r.getBoolean(4),
                    r.getObject(5,Long.class),Objects.requireNonNullElse(r.getString(6),"Unassigned"),
                    Objects.requireNonNullElse(r.getString(7),"No course"),r.getInt(8),r.getInt(9),r.getInt(10),
                    r.getInt(11),r.getObject(12,LocalDate.class),r.getBoolean(13),r.getInt(14),r.getBoolean(15)));
            }
        }
        return rows;
    }

    // One scoped query for every visible student's calendar, including students with no activity.
    public Map<Long,Set<LocalDate>> calendars() throws SQLException {
        String sql="""
            SELECT DISTINCT m.student_id,DATE(e.event_time) study_day
            FROM monitoring_scope m LEFT JOIN study_events e ON e.student_id=m.student_id
            WHERE m.staff_id=?
            """;
        Map<Long,Set<LocalDate>> days=new HashMap<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(sql)) {
            ps.setLong(1,actor());
            try(var rs=ps.executeQuery()) {
                while(rs.next()) {
                    var dates=days.computeIfAbsent(rs.getLong(1),id->new HashSet<>());
                    var day=rs.getObject(2,LocalDate.class);
                    if(day!=null) dates.add(day);
                }
            }
        }
        return days;
    }

    public void recordReport(Set<Long> ids) throws SQLException {
        long staff=actor();
        try(var db=DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                for(long id:ids) {
                    check(db,staff,id);
                    audit(db,staff,"CSV_PREPARED",id,null);
                }
                db.commit();
            } catch(SQLException | RuntimeException e) {db.rollback();throw e;}
        }
    }

    public List<Choice> classes() throws SQLException {
        return choices("""
            SELECT g.id,g.name FROM study_classes g JOIN accounts a ON a.id=? AND a.active AND a.role='STAFF'
            WHERE a.is_system_admin OR EXISTS(SELECT 1 FROM class_teachers x WHERE x.teacher_id=a.id AND x.class_id=g.id AND x.assigned)
            ORDER BY g.name
            """,actor());
    }
    public List<Choice> teachers() throws SQLException {
        if(!admin()) throw new IllegalStateException("System administrator required.");
        return choices("SELECT id,CONCAT(display_name,' (@',username,')') FROM accounts WHERE role='STAFF' AND active AND NOT is_system_admin ORDER BY display_name");
    }
    private List<Choice> choices(String sql,Object... args) throws SQLException {
        List<Choice> result=new ArrayList<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(sql)) {
            bind(ps,args);
            try(var r=ps.executeQuery()) {while(r.next()) result.add(new Choice(r.getLong(1),r.getString(2)));}
        }
        return result;
    }

    private void audit(Connection db,long staff,String event,Long target,Long group) throws SQLException {
        try(var ps=db.prepareStatement("INSERT INTO staff_audit(staff_id,event_name,target_id,class_id) VALUES(?,?,?,?)")) {
            bind(ps,staff,event,target,group);ps.executeUpdate();
        }
    }

    private void change(boolean adminOnly,String event,Long target,Long group,String sql,Object... args) throws SQLException {
        long staff=actor();
        try(var db=DatabaseConnection.getConnection()) {
            db.setAutoCommit(false);
            try {
                if(!exists(db,"SELECT id FROM accounts WHERE id=? AND active AND role='STAFF'"+(adminOnly?" AND is_system_admin":"")+" FOR UPDATE",staff))
                    throw new IllegalStateException("Staff access unavailable.");
                if(target!=null && !event.startsWith("TEACHER_")) {
                    if(!exists(db,"SELECT id FROM accounts WHERE id=? AND role='STUDENT' FOR UPDATE",target))
                        throw new IllegalStateException("Student unavailable.");
                    check(db,staff,target);
                }
                if(group!=null && !exists(db,"SELECT id FROM study_classes WHERE id=?",group))
                    throw new IllegalStateException("Class unavailable.");
                if(event.startsWith("TEACHER_") && !exists(db,"SELECT id FROM accounts WHERE id=? AND active AND role='STAFF' AND NOT is_system_admin FOR UPDATE",target))
                    throw new IllegalStateException("Teacher unavailable.");
                boolean creating=event.equals("CREATE_CLASS") || event.equals("CREATE_STAFF");
                try(var ps=db.prepareStatement(sql,creating?Statement.RETURN_GENERATED_KEYS:Statement.NO_GENERATED_KEYS)) {
                    bind(ps,args);
                    if(ps.executeUpdate()==0 && !sql.contains("DUPLICATE KEY")) throw new IllegalStateException("The record changed. Refresh and retry.");
                    if(creating) try(var keys=ps.getGeneratedKeys()) {
                        if(!keys.next()) throw new SQLException("Missing generated ID.");
                        if(event.equals("CREATE_CLASS")) group=keys.getLong(1);
                        else target=keys.getLong(1);
                    }
                }
                audit(db,staff,event,target,group);
                db.commit();
            } catch(SQLException | RuntimeException e) {db.rollback();throw e;}
        }
    }
    public void createClass(String name) throws SQLException {
        change(true,"CREATE_CLASS",null,null,"INSERT INTO study_classes(name) VALUES(?)",text(name,80));
    }
    public void createTeacher(String username,String name,String hash) throws SQLException {
        change(true,"CREATE_STAFF",null,null,"INSERT INTO accounts(username,display_name,password_hash,role) VALUES(?,?,?,'STAFF')",username,name,hash);
    }
    public void assignTeacher(long teacher,long group,boolean assigned) throws SQLException {
        change(true,assigned?"TEACHER_ADD":"TEACHER_REMOVE",teacher,group,
                "INSERT INTO class_teachers(teacher_id,class_id,assigned) VALUES(?,?,?) ON DUPLICATE KEY UPDATE assigned=?",
                teacher,group,assigned,assigned);
    }
    public void moveStudent(long student,Long group) throws SQLException {
        change(true,"MOVE_STUDENT",student,group,
                "INSERT INTO class_students(student_id,class_id) VALUES(?,?) ON DUPLICATE KEY UPDATE class_id=?",student,group,group);
    }
    public void setActive(long student,boolean active) throws SQLException {
        change(true,active?"ENABLE":"DISABLE",student,null,"UPDATE accounts SET active=? WHERE id=? AND role='STUDENT'",active,student);
    }
    private String text(String value,int limit) {
        if(value==null || value.isBlank() || value.strip().length()>limit) throw new IllegalArgumentException("Enter 1–"+limit+" characters.");
        return value.strip();
    }
    public void note(long student,String body) throws SQLException {
        change(false,"NOTE",student,null,"INSERT INTO teacher_notes(student_id,author_id,body) VALUES(?,?,?)",student,actor(),text(body,2000));
    }
    public void assign(long student,String body,LocalDate due) throws SQLException {
        if(due!=null && due.isBefore(com.tofudev.nori.service.DailyPlanService.today())) throw new IllegalArgumentException("Choose today or a future date.");
        change(false,"ASSIGN",student,null,"INSERT INTO teacher_tasks(student_id,author_id,body,due_date) VALUES(?,?,?,?)",student,actor(),text(body,500),due);
    }
    public void cancel(long student,long task) throws SQLException {
        change(false,"CANCEL_TASK",student,null,"UPDATE teacher_tasks SET cancelled=TRUE WHERE id=? AND student_id=? AND author_id=? AND completed_at IS NULL AND NOT cancelled",task,student,actor());
    }

    public List<Task> myTasks() throws SQLException {
        return tasksFor(studentId(),null);
    }
    private long studentId() {
        if(!SessionManager.hasRole(UserRole.STUDENT)) throw new IllegalStateException("Student sign-in required.");
        return SessionManager.getCurrentUser().getId();
    }
    public void complete(long task) throws SQLException {
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(
                "UPDATE teacher_tasks SET completed_at=CURRENT_TIMESTAMP WHERE id=? AND student_id=? AND completed_at IS NULL AND NOT cancelled")) {
            bind(ps,task,studentId());
            if(ps.executeUpdate()!=1) throw new IllegalStateException("Task changed. Refresh Studyboard.");
        }
    }
    public List<Task> assigned(long student) throws SQLException {
        requireStudent(student);
        return tasksFor(student,actor());
    }
    private List<Task> tasksFor(long student,Long author) throws SQLException {
        String sql="""
                SELECT t.id,a.display_name,t.body,t.due_date,t.completed_at FROM teacher_tasks t JOIN accounts a ON a.id=t.author_id
                WHERE t.student_id=? AND NOT t.cancelled
                """+(author==null?" AND t.completed_at IS NULL":" AND t.author_id=?")+" ORDER BY t.due_date IS NULL,t.due_date,t.id";
        List<Task> result=new ArrayList<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(sql)) {
            ps.setLong(1,student);
            if(author!=null) ps.setLong(2,author);
            try(var r=ps.executeQuery()) {while(r.next()) result.add(new Task(r.getLong(1),r.getString(2),r.getString(3),r.getObject(4,LocalDate.class),r.getObject(5)!=null));}
        }
        return result;
    }

    public List<String> notes(long student) throws SQLException {
        requireStudent(student);
        return lines("SELECT created_at,body FROM teacher_notes WHERE student_id=? AND author_id=? ORDER BY id DESC",student,actor());
    }
    private List<String> lines(String sql,Object... args) throws SQLException {
        List<String> result=new ArrayList<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(sql)) {
            bind(ps,args);
            try(var r=ps.executeQuery()) {
                while(r.next()) {
                    StringJoiner line=new StringJoiner("  ·  ");
                    for(int i=1;i<=r.getMetaData().getColumnCount();i++) line.add(r.getString(i));
                    result.add(line.toString());
                }
            }
        }
        return result;
    }

    public List<String> classLinks() throws SQLException {
        if(!admin()) throw new IllegalStateException("Administrator required.");
        return lines("SELECT g.name,a.username FROM class_teachers x JOIN study_classes g ON g.id=x.class_id JOIN accounts a ON a.id=x.teacher_id WHERE x.assigned ORDER BY g.name,a.username");
    }
    public List<String> auditLog() throws SQLException {
        if(!admin()) throw new IllegalStateException("Administrator required.");
        return lines("SELECT h.created_at,a.username,h.event_name,COALESCE(s.username,'—'),COALESCE(g.name,'—') FROM staff_audit h JOIN accounts a ON a.id=h.staff_id LEFT JOIN accounts s ON s.id=h.target_id LEFT JOIN study_classes g ON g.id=h.class_id ORDER BY h.id DESC LIMIT 50");
    }

    public List<String> activity(long student) throws SQLException {
        requireStudent(student);
        return lines("""
            SELECT DATE(event_time),CONCAT(COUNT(*),' activities'),CONCAT(SUM(minutes_estimate),' estimated min')
            FROM study_events WHERE student_id=? GROUP BY DATE(event_time) ORDER BY DATE(event_time) DESC
            """,student);
    }
    public List<String> weaknesses(long student) throws SQLException {
        requireStudent(student);
        return lines("""
            SELECT l.title,s.title,k.title,CONCAT(SUM(CASE WHEN NOT t.is_correct THEN 1 ELSE 0 END),' misses / ',COUNT(*),' attempts')
            FROM practice_attempts t JOIN cards k ON k.id=t.practice_card_id JOIN activities a ON a.id=k.activity_id
            JOIN sections s ON s.id=a.section_id JOIN lessons l ON l.id=s.lesson_id
            WHERE t.student_id=? GROUP BY l.title,s.title,k.title,k.id
            HAVING SUM(CASE WHEN NOT t.is_correct THEN 1 ELSE 0 END)>0
            ORDER BY SUM(CASE WHEN NOT t.is_correct THEN 1 ELSE 0 END) DESC,k.id
            """,student);
    }
    public String flashStats(long student,LocalDate today) throws SQLException {
        requireStudent(student);
        return lines("""
            SELECT CONCAT(COUNT(*),' active cards'),
              CONCAT(COALESCE(SUM(CASE WHEN due_date<=? AND (builtin_card_id IS NULL OR last_rating IS NOT NULL) THEN 1 ELSE 0 END),0),' due'),
              CONCAT(COALESCE(SUM(CASE WHEN last_rating IN ('AGAIN','HARD') THEN 1 ELSE 0 END),0),' weak'),
              CONCAT((SELECT COUNT(*) FROM flashcard_reviews r JOIN flashcards x ON x.id=r.flashcard_id WHERE x.student_id=?),' reviews')
            FROM flashcards WHERE student_id=? AND NOT archived
            """,today,student,student).getFirst();
    }

    public List<Attempt> attempts(long student) throws SQLException {
        requireStudent(student);
        String sql="""
            SELECT f.id,l.title,COALESCE(f.submitted_at,f.started_at),f.score,q.position_no,q.prompt,q.selected_no,q.correct_no,
                   q.option_a,q.option_b,q.option_c,q.option_d
            FROM fundamentals_attempts f JOIN lessons l ON l.id=f.lesson_id
            LEFT JOIN fundamentals_answers q ON q.attempt_id=f.id AND f.score IS NOT NULL AND q.selected_no<>q.correct_no
            WHERE f.student_id=? ORDER BY f.id DESC,q.position_no
            """;
        Map<Long,Attempt> result=new LinkedHashMap<>();
        try(var db=DatabaseConnection.getConnection();var ps=db.prepareStatement(sql)) {
            ps.setLong(1,student);
            try(var r=ps.executeQuery()) {
                while(r.next()) {
                    long id=r.getLong(1);
                    result.putIfAbsent(id,new Attempt(id,r.getString(2),r.getObject(3,LocalDateTime.class),r.getObject(4,Integer.class),new ArrayList<>()));
                    if(r.getObject(5)!=null) result.get(id).mistakes().add(r.getInt(5)+". "+r.getString(6)+"\nSelected "+r.getString(8+r.getInt(7))+"  ·  Correct "+r.getString(8+r.getInt(8)));
                }
            }
        }
        return List.copyOf(result.values());
    }
}
