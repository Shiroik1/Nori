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

    public StudentProfile(long studentId, JapaneseExperience experience, KanaKnowledge kanaKnowledge, LearningGoal learningGoal, Integer availableMinutes, Integer dailyGoalMinutes, Boolean hasExamTarget, String examLevel, LocalDate examDate, int revisionWeeks, Long recommendedCourseId, Long selectedCourseId, OnboardingMode onboardingMode, int onboardingStep, boolean onboardingCompleted) {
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

    public long getStudentId() {
        return studentId;
    }

    public JapaneseExperience getExperience() {
        return experience;
    }

    public KanaKnowledge getKanaKnowledge() {
        return kanaKnowledge;
    }

    public LearningGoal getLearningGoal() {
        return learningGoal;
    }

    public Integer getAvailableMinutes() {
        return availableMinutes;
    }

    public Integer getDailyGoalMinutes() {
        return dailyGoalMinutes;
    }

    public Boolean getHasExamTarget() {
        return hasExamTarget;
    }

    public void setHasExamTarget(Boolean hasExamTarget) {
        this.hasExamTarget = hasExamTarget;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public int getRevisionWeeks() {
        return revisionWeeks;
    }

    public Long getRecommendedCourseId() {
        return recommendedCourseId;
    }

    public Long getSelectedCourseId() {
        return selectedCourseId;
    }

    public OnboardingMode getOnboardingMode() {
        return onboardingMode;
    }

    public int getOnboardingStep() {
        return onboardingStep;
    }

    public boolean isOnboardingCompleted() {
        return onboardingCompleted;
    }

    public String getExamLevel() {
        return examLevel;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public void setExperience(JapaneseExperience experience) {
        this.experience = experience;
    }

    public void setKanaKnowledge(KanaKnowledge kanaKnowledge) {
        this.kanaKnowledge = kanaKnowledge;
    }

    public void setLearningGoal(LearningGoal learningGoal) {
        this.learningGoal = learningGoal;
    }

    public void setAvailableMinutes(Integer availableMinutes) {
        this.availableMinutes = availableMinutes;
    }

    public void setDailyGoalMinutes(Integer dailyGoalMinutes) {
        this.dailyGoalMinutes = dailyGoalMinutes;
    }

    public void setExamLevel(String examLevel) {
        this.examLevel = examLevel;
    }

    public void setExamDate(LocalDate examDate) {
        this.examDate = examDate;
    }

    public void setRevisionWeeks(int revisionWeeks) {
        this.revisionWeeks = revisionWeeks;
    }

    public void setSelectedCourseId(Long selectedCourseId) {
        this.selectedCourseId = selectedCourseId;
    }

    public void setRecommendedCourseId(Long recommendedCourseId) {
        this.recommendedCourseId = recommendedCourseId;
    }

    public void setOnboardingStep(int onboardingStep) {
        this.onboardingStep = onboardingStep;
    }

    public void setOnboardingCompleted(boolean onboardingCompleted) {
        this.onboardingCompleted = onboardingCompleted;
    }
}
