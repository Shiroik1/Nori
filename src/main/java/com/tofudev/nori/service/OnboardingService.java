package com.tofudev.nori.service;

import com.tofudev.nori.dao.CourseDAO;
import com.tofudev.nori.dao.StudentProfileDAO;
import com.tofudev.nori.model.Course;
import com.tofudev.nori.model.OnboardingMode;
import com.tofudev.nori.model.StudentProfile;
import com.tofudev.nori.model.UserRole;
import com.tofudev.nori.util.SessionManager;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

public class OnboardingService {
    private static final ZoneId NORI_ZONE = ZoneId.of("Asia/Yangon");
    private final StudentProfileDAO studentProfileDAO = new StudentProfileDAO();
    private final CourseDAO courseDAO = new CourseDAO();

    private void requireCurrentStudent(long studentId){
        if(!SessionManager.hasRole(UserRole.STUDENT)){
            throw new IllegalStateException("Student authentication is required.");
        }

        long currentStudentId = SessionManager.getCurrentUser().getId();

        if(studentId != currentStudentId){
            throw new IllegalStateException("You can't access other student's profile.");
        }
    }

    public StudentProfile getOrCreateProfile(long studentId) throws SQLException{
        requireCurrentStudent(studentId);
        StudentProfile profile = studentProfileDAO.findByStudentId(studentId);
        if(profile != null){
            return profile;
        }
        boolean success = studentProfileDAO.create(studentId);
        if(!success){
            throw new IllegalStateException("Unable to create a profile.");
        }
        profile = studentProfileDAO.findByStudentId(studentId);
        if(profile == null){
            throw new IllegalStateException("Unable to retrieve the newly created profile.");
        }
        return profile;
    }

    public boolean saveDraft(StudentProfile profile) throws SQLException{
        if(profile == null){
            throw new IllegalArgumentException("Student profile is required");
        }

        requireCurrentStudent(profile.getStudentId());

        if(profile.isOnboardingCompleted()){
            throw new IllegalStateException("Onboarding has already been completed.");
        }

        StudentProfile existingProfile = studentProfileDAO.findByStudentId(profile.getStudentId());
        if(existingProfile == null){
            throw new IllegalStateException("Profile is missing.");
        }
        if(existingProfile.isOnboardingCompleted()){
            throw new IllegalStateException("Onboarding has already been completed.");
        }

        int step = profile.getOnboardingStep();
        if(step < 1 || step > 7){
            throw new IllegalArgumentException("Invalid onboarding step.");
        }

        return studentProfileDAO.save(profile);
    }

    private void validateFinalProfile(StudentProfile profile)
            throws SQLException {

        if (profile == null) {
            throw new IllegalArgumentException(
                    "Student profile is required."
            );
        }

        OnboardingMode mode = profile.getOnboardingMode();

        if (mode == null) {
            throw new IllegalArgumentException(
                    "Invalid onboarding mode."
            );
        }

        if(mode != OnboardingMode.QUESTIONNAIRE){
            throw new IllegalArgumentException("The onboarding questionnaire must be completed.");
        }

            if (profile.getExperience() == null) {
                throw new IllegalArgumentException(
                        "Japanese learning experience is required."
                );
            }

            if (profile.getKanaKnowledge() == null) {
                throw new IllegalArgumentException(
                        "Kana knowledge is required."
                );
            }

            if (profile.getLearningGoal() == null) {
                throw new IllegalArgumentException(
                        "Please select your learning goal."
                );
            }

            if (profile.getAvailableMinutes() == null
                    || profile.getAvailableMinutes() <= 0) {

                throw new IllegalArgumentException(
                        "Available study time must be greater than zero."
                );
            }

            if(profile.getHasExamTarget() == null){
                throw new IllegalArgumentException("Please answer the examination target question.");
            }

        // Daily study goal validation
        Integer dailyGoal = profile.getDailyGoalMinutes();

        if (dailyGoal == null || dailyGoal < 10 || dailyGoal > 240) {
            throw new IllegalArgumentException(
                    "Daily study goal must be between 10 and 240 minutes."
            );
        }

        // Examination validation
        validateExamTarget(profile);

        // Course validation
        validateSelectedCourse(profile);
    }

    private void validateExamTarget(StudentProfile profile) {

        String examLevel = profile.getExamLevel();
        LocalDate examDate = profile.getExamDate();

        boolean hasExamTarget =
                examLevel != null || examDate != null;

        if (hasExamTarget) {

            if (examLevel == null || examLevel.isBlank()) {
                throw new IllegalArgumentException(
                        "Please select your target JLPT level."
                );
            }

            if (!Set.of("N5", "N4", "N3", "N2", "N1")
                    .contains(examLevel)) {

                throw new IllegalArgumentException(
                        "Invalid JLPT examination level."
                );
            }

            if (examDate == null) {
                throw new IllegalArgumentException(
                        "Please select your examination date."
                );
            }

            if (examDate.isBefore(LocalDate.now(NORI_ZONE))) {
                throw new IllegalArgumentException(
                        "Examination date cannot be in the past."
                );
            }
        }

        if (profile.getRevisionWeeks() < 0) {
            throw new IllegalArgumentException(
                    "Revision weeks cannot be negative."
            );
        }
    }

    private void validateSelectedCourse(StudentProfile profile)
            throws SQLException {

        Long selectedCourseId = profile.getSelectedCourseId();

        if (selectedCourseId == null) {
            throw new IllegalArgumentException(
                    "Please select your starting course."
            );
        }

        Course course = courseDAO.findById(selectedCourseId);

        if (course == null) {
            throw new IllegalArgumentException(
                    "Selected course does not exist."
            );
        }

        if (!course.isSelectable()) {
            throw new IllegalArgumentException(
                    "Selected course is currently unavailable."
            );
        }
    }

    public List<Course> getSelectableCourses() throws SQLException{
        return courseDAO.findSelectableCourses();
    }

    public boolean completeOnboarding(StudentProfile profile) throws SQLException{
        if(profile == null){
            throw new IllegalArgumentException("Student profile is required.");
        }

        requireCurrentStudent(profile.getStudentId());

        StudentProfile existingProfile = studentProfileDAO.findByStudentId(profile.getStudentId());

        if(existingProfile == null){
            throw new IllegalStateException("Student profile is missing.");
        }

        if(existingProfile.isOnboardingCompleted()){
            throw new IllegalStateException("Onboarding has already been completed.");
        }

        validateFinalProfile(profile);
        profile.setOnboardingCompleted(true);
        boolean saved = false;

        try{
            saved = studentProfileDAO.save(profile);
            return saved;
        }
        finally {
            if(!saved){
                profile.setOnboardingCompleted(false);
            }
        }
    }

    public boolean isComplete(long studentId) throws SQLException{
        requireCurrentStudent(studentId);
        StudentProfile profile = studentProfileDAO.findByStudentId(studentId);
        return profile != null && profile.isOnboardingCompleted();
    }
}
