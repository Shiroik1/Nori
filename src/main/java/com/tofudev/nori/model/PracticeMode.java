package com.tofudev.nori.model;

public enum PracticeMode {
    UNANSWERED("Unanswered questions"), MISTAKES("Review mistakes"), REVIEW("Mixed review");

    private final String title;

    // Initialize practice mode with the supplied values.
    PracticeMode(String title) {
        this.title = title;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }
}
