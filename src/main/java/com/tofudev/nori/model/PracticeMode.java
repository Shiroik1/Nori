package com.tofudev.nori.model;

public enum PracticeMode {
    UNANSWERED("Unanswered questions"),
    MISTAKES("Review mistakes"),
    REVIEW("Mixed review");

    private final String title;
    PracticeMode(String title) { this.title = title; }
    public String getTitle() { return title; }
}
