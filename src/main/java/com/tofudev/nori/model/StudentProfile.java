package com.tofudev.nori.model;

import java.time.LocalDate;

public class StudentProfile {
    private long studentId;
    private JapaneseExperience experience;
    private KanaKnowledge kanaKnowledge;
    private LearningGoal learningGoal;
    private Integer availableMinutes;
    private Integer dailyGoalMinutes;
    private Boolean hasExamTarget;
    private String examLevel;
    private LocalDate examDate;
    private int revisionWeeks;
    private Long recommendedCourseId;
    private Long selectedCourseId;
    private OnboardingMode onboardingMode;
    private int onboardingStep;
    private boolean onboardingCompleted;

    // Initialize student profile with the supplied values.
    public StudentProfile(long studentId, JapaneseExperience experience, KanaKnowledge kanaKnowledge,
            LearningGoal learningGoal, Integer availableMinutes, Integer dailyGoalMinutes, Boolean hasExamTarget,
            String examLevel, LocalDate examDate, int revisionWeeks, Long recommendedCourseId, Long selectedCourseId,
            OnboardingMode onboardingMode, int onboardingStep, boolean onboardingCompleted) {
        this.studentId = studentId;
        this.experience = experience;
        this.kanaKnowledge = kanaKnowledge;
        this.learningGoal = learningGoal;
        this.availableMinutes = availableMinutes;
        this.dailyGoalMinutes = dailyGoalMinutes;
        this.hasExamTarget = hasExamTarget;
        this.examLevel = examLevel;
        this.examDate = examDate;
        this.revisionWeeks = revisionWeeks;
        this.recommendedCourseId = recommendedCourseId;
        this.selectedCourseId = selectedCourseId;
        this.onboardingMode = onboardingMode;
        this.onboardingStep = onboardingStep;
        this.onboardingCompleted = onboardingCompleted;
    }

    // Return the student ID.
    public long getStudentId() {
        return studentId;
    }

    // Return the experience.
    public JapaneseExperience getExperience() {
        return experience;
    }

    // Return the kana knowledge.
    public KanaKnowledge getKanaKnowledge() {
        return kanaKnowledge;
    }

    // Return the learning goal.
    public LearningGoal getLearningGoal() {
        return learningGoal;
    }

    // Return the available minutes.
    public Integer getAvailableMinutes() {
        return availableMinutes;
    }

    // Return the daily goal minutes.
    public Integer getDailyGoalMinutes() {
        return dailyGoalMinutes;
    }

    // Return the has exam target.
    public Boolean getHasExamTarget() {
        return hasExamTarget;
    }

    // Update the has exam target value.
    public void setHasExamTarget(Boolean hasExamTarget) {
        this.hasExamTarget = hasExamTarget;
    }

    // Return the exam date.
    public LocalDate getExamDate() {
        return examDate;
    }

    // Return the revision weeks.
    public int getRevisionWeeks() {
        return revisionWeeks;
    }

    // Return the recommended course ID.
    public Long getRecommendedCourseId() {
        return recommendedCourseId;
    }

    // Return the selected course ID.
    public Long getSelectedCourseId() {
        return selectedCourseId;
    }

    // Return the onboarding mode.
    public OnboardingMode getOnboardingMode() {
        return onboardingMode;
    }

    // Return the onboarding step.
    public int getOnboardingStep() {
        return onboardingStep;
    }

    // Check whether onboarding completed is true.
    public boolean isOnboardingCompleted() {
        return onboardingCompleted;
    }

    // Return the exam level.
    public String getExamLevel() {
        return examLevel;
    }

    // Update the student ID value.
    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    // Update the experience value.
    public void setExperience(JapaneseExperience experience) {
        this.experience = experience;
    }

    // Update the kana knowledge value.
    public void setKanaKnowledge(KanaKnowledge kanaKnowledge) {
        this.kanaKnowledge = kanaKnowledge;
    }

    // Update the learning goal value.
    public void setLearningGoal(LearningGoal learningGoal) {
        this.learningGoal = learningGoal;
    }

    // Update the available minutes value.
    public void setAvailableMinutes(Integer availableMinutes) {
        this.availableMinutes = availableMinutes;
    }

    // Update the daily goal minutes value.
    public void setDailyGoalMinutes(Integer dailyGoalMinutes) {
        this.dailyGoalMinutes = dailyGoalMinutes;
    }

    // Update the exam level value.
    public void setExamLevel(String examLevel) {
        this.examLevel = examLevel;
    }

    // Update the exam date value.
    public void setExamDate(LocalDate examDate) {
        this.examDate = examDate;
    }

    // Update the revision weeks value.
    public void setRevisionWeeks(int revisionWeeks) {
        this.revisionWeeks = revisionWeeks;
    }

    // Update the selected course ID value.
    public void setSelectedCourseId(Long selectedCourseId) {
        this.selectedCourseId = selectedCourseId;
    }

    // Update the recommended course ID value.
    public void setRecommendedCourseId(Long recommendedCourseId) {
        this.recommendedCourseId = recommendedCourseId;
    }

    // Update the onboarding step value.
    public void setOnboardingStep(int onboardingStep) {
        this.onboardingStep = onboardingStep;
    }

    // Update the onboarding completed value.
    public void setOnboardingCompleted(boolean onboardingCompleted) {
        this.onboardingCompleted = onboardingCompleted;
    }
}
