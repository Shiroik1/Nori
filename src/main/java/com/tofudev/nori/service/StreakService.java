package com.tofudev.nori.service;

import com.tofudev.nori.dao.StudyDayDAO;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class StreakService {
    private final StudyDayDAO dao=new StudyDayDAO();

    public record Stats(int current,int longest,Set<LocalDate> days,LocalDate today) {
        public boolean studiedToday() {return days.contains(today);}
        public int total() {return days.size();}
        public String currentLabel() {return current+(current==1?" day":" days");}
    }

    public Stats currentStudent() throws SQLException {
        if(!SessionManager.hasRole(UserRole.STUDENT)) throw new IllegalStateException("Student sign-in required.");
        return calculate(dao.studyDays(SessionManager.getCurrentUser().getId()),DailyPlanService.today());
    }

    public static Stats calculate(Collection<LocalDate> activity,LocalDate today) {
        TreeSet<LocalDate> days=new TreeSet<>(activity);
        days.removeIf(d->d.isAfter(today));
        int run=0,best=0;
        LocalDate last=null;
        for(LocalDate day:days) {
            run=last!=null && day.equals(last.plusDays(1))?run+1:1;
            best=Math.max(best,run);
            last=day;
        }
        if(last==null || last.isBefore(today.minusDays(1))) run=0;
        return new Stats(run,best,Set.copyOf(days),today);
    }

    public record Summary(String name,int current,int longest,int total) {}
    public List<Summary> studentSummaries() throws SQLException {
        if(!SessionManager.hasRole(UserRole.STAFF) || !SessionManager.getCurrentUser().isSystemAdmin())
            throw new IllegalStateException("Student statistics require administrator access.");
        List<Summary> rows=new ArrayList<>();
        LocalDate today=DailyPlanService.today();
        for(var student:dao.students().entrySet()) {
            Stats s=calculate(dao.studyDays(student.getKey()),today);
            rows.add(new Summary(student.getValue(),s.current(),s.longest(),s.total()));
        }
        return rows;
    }

    public enum Mood { WELCOME, CHEER, PROUD, FOCUSED, HAPPY }
    public record Tip(Mood mood,String message) {}
    public static Tip sensei(Stats stats,boolean finished,boolean due,boolean weak) {
        int run=stats.current();
        if(stats.studiedToday() && (Set.of(3,7,14,30,60,100,365).contains(run) || run%50==0))
            return new Tip(Mood.CHEER,run+" days in a row! おめでとう！ You reached a new milestone.");
        if(finished && stats.studiedToday()) return new Tip(Mood.PROUD,"Today's plan is complete. よくできました！");
        if(run==0 && stats.total()>0) return new Tip(Mood.WELCOME,"Welcome back! One card is enough to start a new streak.");
        if(due) return new Tip(Mood.FOCUSED,"You have reviews due. Try recalling each answer before revealing it.");
        if(weak) return new Tip(Mood.FOCUSED,"Let's revisit a tricky question. Take your time and read the explanation.");
        if(stats.studiedToday()) return new Tip(Mood.HAPPY,"Today's study is recorded. Come back tomorrow to keep your streak going.");
        if(run>0) return new Tip(Mood.WELCOME,"Keep your "+run+"-day streak going with one study card or review today.");
        return new Tip(Mood.WELCOME,"ようこそ！ Complete your first study card or rate a flashcard to start a streak.");
    }
}
