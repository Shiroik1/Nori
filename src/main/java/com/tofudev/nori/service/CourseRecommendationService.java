package com.tofudev.nori.service;

import com.tofudev.nori.dao.CourseDAO;
import com.tofudev.nori.dao.StudentProfileDAO;
import com.tofudev.nori.model.Course;
import com.tofudev.nori.model.JapaneseExperience;
import com.tofudev.nori.model.KanaKnowledge;
import com.tofudev.nori.model.StudentProfile;

import java.sql.SQLException;

public class CourseRecommendationService {
    private final CourseDAO courseDAO = new CourseDAO();
    private final StudentProfileDAO studentProfileDAO = new StudentProfileDAO();

    // Choose a starting course based on Japanese experience and kana knowledge.
    public Course recommendCourse(StudentProfile profile) throws SQLException {
        JapaneseExperience experience = profile.getExperience();
        KanaKnowledge kanaKnowledge = profile.getKanaKnowledge();
        String courseCode;

        if (profile == null) {
            throw new IllegalArgumentException("Student profile is required.");
        }
        if (experience == null) {
            throw new IllegalArgumentException("Please select your Japanese learning experience.");
        }

        if (experience == JapaneseExperience.NEVER || kanaKnowledge != KanaKnowledge.BOTH) {
            courseCode = "FUNDAMENTALS";
        } else {
            courseCode = "N5";
        }

        Course course = courseDAO.findByCode(courseCode);
        if (course == null) {
            throw new IllegalStateException("Recommended course is unavailable: " + courseCode);
        }

        return course;
    }

    // Explain the course recommendation based on questionnaire answers.
    public String getRecommendationReason(StudentProfile profile) {
        JapaneseExperience experience = profile.getExperience();
        KanaKnowledge kanaKnowledge = profile.getKanaKnowledge();

        if (experience == JapaneseExperience.NEVER) {
            return "Since your are new to Japanese, we recommend " + "starting with hiragana, katakana and basic "
                    + "Japanese sounds.";
        }

        if (kanaKnowledge != KanaKnowledge.BOTH) {
            return "You should become comfortable reading " + "hiragana and katakana before studying "
                    + "N5 grammar and vocabulary.";
        }

        if (experience == JapaneseExperience.N5 || experience == JapaneseExperience.N4_OR_HIGHER) {
            return "You report previous N5 or higher-level study. " + "N5 revision is currently available while "
                    + "higher courses are being prepared.";
        }

        return "You already know the fundamental writing systems " + "and are ready to begin the N5 curriculum.";
    }

    // Recommend a daily study target from the available time.
    public int recommendDailyGoal(StudentProfile profile) {
        Integer availableMinutes = profile.getAvailableMinutes();

        if (availableMinutes == null || availableMinutes <= 0) {
            throw new IllegalArgumentException("Available study time must be greater than zero.");
        }

        return availableMinutes;
    }
}
