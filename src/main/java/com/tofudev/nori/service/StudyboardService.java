package com.tofudev.nori.service;

import com.tofudev.nori.dao.CourseDAO;
import com.tofudev.nori.dao.StudentProfileDAO;
import com.tofudev.nori.model.Course;
import com.tofudev.nori.model.StudentProfile;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;

import java.sql.SQLException;

public class StudyboardService {
    private final StudentProfileDAO studentProfileDAO = new StudentProfileDAO();
    private final CourseDAO courseDAO = new CourseDAO();

    // Load the signed-in student’s completed onboarding profile.
    public StudentProfile getCurrentProfile() throws SQLException {
        if (!SessionManager.hasRole(UserRole.STUDENT)) {
            throw new IllegalArgumentException("Student authentication is required.");
        }

        long currentUserId = SessionManager.getCurrentUser().getId();

        StudentProfile currentUserProfile = studentProfileDAO.findByStudentId(currentUserId);

        if (currentUserProfile == null) {
            throw new IllegalArgumentException("Cannot retrieve user's profile.");
        }

        if (!currentUserProfile.isOnboardingCompleted()) {
            throw new IllegalStateException("User's onboarding process is not yet completed.");
        }

        return currentUserProfile;
    }

    // Load the course selected in the student profile.
    public Course getSelectedCourse(StudentProfile profile) throws SQLException {
        long courseId = profile.getSelectedCourseId();

        Course currentCourse = courseDAO.findById(courseId);

        if (currentCourse == null) {
            throw new IllegalArgumentException("Cannot retrieve current course information.");
        }

        return currentCourse;
    }
}
