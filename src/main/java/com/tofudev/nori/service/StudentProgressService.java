package com.tofudev.nori.service;

import com.tofudev.nori.dao.*;
import com.tofudev.nori.dao.StudentProgressDAO.SectionCounts;
import com.tofudev.nori.model.*;
import com.tofudev.nori.util.SessionManager;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.*;

public class StudentProgressService {
    public enum LessonState {
        COMING_SOON("Coming soon"), NOT_STARTED("Not started"), IN_PROGRESS("In progress"),
        ASSESSMENT_PENDING("Assessment coming soon"), ASSESSMENT_READY("Assessment ready"),
        ASSESSMENT_IN_PROGRESS("Assessment in progress"), RETAKE("Retake assessment"), COMPLETE("Completed");
        private final String label;
        LessonState(String label) { this.label=label; }
        public String label() { return label; }
    }
    public record SectionProgress(Section section,SectionCounts counts) {
        public String state() {
            if(counts.total()==0) return "Coming soon";
            if(counts.complete()) return "Completed";
            if(counts.requiredTotal()>0 && counts.requiredDone()==counts.requiredTotal()) return "Required cards complete";
            if(counts.done()>0) return "In progress";
            return "Not started";
        }
    }
    public record LessonProgress(Lesson lesson,List<SectionProgress> sections,SectionCounts counts,
                                 LessonAssessmentDAO.Status assessment,LessonState state) {
        public boolean complete() { return state==LessonState.COMPLETE; }
        public int completedSections() { return (int)sections.stream().filter(s->s.counts().complete()).count(); }
    }
    public record Category(String name,int done,int total) {
        public Category add(int d,int t) { return new Category(name,done+d,total+t); }
    }
    public record CourseProgress(Course course,List<LessonProgress> lessons,SectionCounts counts,List<Category> categories) {
        public int completedLessons() {return (int)lessons.stream().filter(LessonProgress::complete).count();}
        public int publishedLessons() {return (int)lessons.stream().filter(l->l.assessment()!=null).count();}
        public boolean complete() {return course.isSelectable() && !lessons.isEmpty() && completedLessons()==lessons.size();}
        public BigDecimal remainingMinutes() {return counts.requiredMinutes().subtract(counts.completedMinutes()).max(BigDecimal.ZERO);}
        // Sequential recommendations stop at unpublished/unfinished slots; browsing remains free.
        public LessonProgress nextLesson() {return lessons.stream().filter(l->!l.complete()).findFirst().orElse(null);}
    }

    private final StudentProgressDAO dao=new StudentProgressDAO();

    private long student() {
        if(!SessionManager.hasRole(UserRole.STUDENT)) throw new IllegalStateException("Student authentication is required.");
        return SessionManager.getCurrentUser().getId();
    }

    public List<CourseProgress> roadmap() throws SQLException {
        long student=student();
        Map<Long,SectionCounts> sections=dao.sections(student);
        List<CourseProgress> result=new ArrayList<>();
        for(Course course:new CourseDAO().findAll()) result.add(loadCourse(course,sections,null));
        return result;
    }

    public CourseProgress course(long courseId) throws SQLException {
        long student=student();
        Course course=new CourseDAO().findById(courseId);
        if(course==null || !course.isSelectable()) throw new IllegalArgumentException("Course is unavailable.");
        return loadCourse(course,dao.sections(student),null);
    }

    public List<CourseProgress> monitoredRoadmap(long studentId) throws SQLException {
        new MonitoringDAO().requireStudent(studentId);
        var sections=dao.sections(studentId);
        List<CourseProgress> result=new ArrayList<>();
        for(var course:new CourseDAO().findSelectableCourses()) result.add(loadCourse(course,sections,studentId));
        return result;
    }

    private CourseProgress loadCourse(Course course,Map<Long,SectionCounts> available,Long monitored) throws SQLException {
        List<LessonProgress> lessons=new ArrayList<>();
        Map<String,Category> categories=new LinkedHashMap<>();
        SectionCounts courseCounts=SectionCounts.EMPTY;
        for(Lesson lesson:new LessonDAO().findByCourseId(course.getId())) {
            if(!course.isSelectable() || !lesson.isPublished()) {
                lessons.add(new LessonProgress(lesson,List.of(),SectionCounts.EMPTY,null,LessonState.COMING_SOON));
                continue;
            }
            List<SectionProgress> sections=new ArrayList<>();
            SectionCounts counts=SectionCounts.EMPTY;
            for(Section section:new SectionDAO().findByLessonId(lesson.getId())) {
                if("ASSESSMENT".equals(section.getSectionType())) continue;
                SectionCounts c=available.getOrDefault(section.getId(),SectionCounts.EMPTY);
                sections.add(new SectionProgress(section,c));
                counts=counts.plus(c);
                String category=category(section.getSectionType());
                if(c.studyTotal()>0) categories.put(category,categories.getOrDefault(category,new Category(category,0,0))
                        .add(c.studyDone(),c.studyTotal()));
            }
            var assessments=new LessonAssessmentDAO();
            var assessment=monitored==null ? assessments.status(lesson.getId()) : assessments.monitoredStatus(monitored,lesson.getId());
            lessons.add(new LessonProgress(lesson,List.copyOf(sections),counts,assessment,state(assessment,counts)));
            courseCounts=courseCounts.plus(counts);
        }
        if(courseCounts.practiceTotal()>0) categories.put("Practice",new Category("Practice",courseCounts.practiceDone(),courseCounts.practiceTotal()));
        return new CourseProgress(course,List.copyOf(lessons),courseCounts,List.copyOf(categories.values()));
    }

    public static LessonState state(LessonAssessmentDAO.Status assessment,SectionCounts counts) {
        if(assessment==null || !assessment.published()) return LessonState.COMING_SOON;
        if(assessment.requiredComplete() && assessment.passed()) return LessonState.COMPLETE;
        if(assessment.openAttempt()!=null) return LessonState.ASSESSMENT_IN_PROGRESS;
        if(assessment.requiredComplete()) {
            if(assessment.bankSize()<LessonAssessmentDAO.MIN_BANK) return LessonState.ASSESSMENT_PENDING;
            return assessment.submitted()>0?LessonState.RETAKE:LessonState.ASSESSMENT_READY;
        }
        if(counts.total()==0) return LessonState.COMING_SOON;
        return counts.done()>0?LessonState.IN_PROGRESS:LessonState.NOT_STARTED;
    }

    public static String category(String type) {
        return switch(type) {
            case "KANA" -> "Kana";
            case "VOCABULARY" -> "Vocabulary";
            case "KANJI" -> "Kanji";
            case "GRAMMAR","GRAMMER" -> "Grammar";
            case "READING" -> "Reading";
            case "LISTENING" -> "Listening";
            default -> type;
        };
    }

    public StudentProgressDAO.Accuracy accuracy(long courseId) throws SQLException {return dao.accuracy(student(),courseId);}
    public List<StudentProgressDAO.Event> recent(long courseId) throws SQLException {return dao.recent(student(),courseId);}
}
