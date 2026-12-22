package com.tofudev.nori.model;

import java.time.LocalDate;

public record Flashcard(long id, long studentId, String deck, String front, String back, String notes, LocalDate due,
        int interval, String rating, int revision, int reviews, boolean builtIn) {
    // Format the deck name for display.
    public String deckLabel() {
        return builtIn ? deck + " · Built-in" : deck;
    }

    // Check whether this flashcard has been reviewed yet.
    public boolean unstarted() {
        return builtIn && rating == null;
    }

    // Describe the flashcard’s current review schedule.
    public String scheduleLabel() {
        return unstarted() ? "New" : "Due " + due;
    }

    // Determine whether the flashcard is due by the requested date.
    public boolean dueOn(LocalDate date) {
        return !unstarted() && !due.isAfter(date);
    }

    // Determine whether the flashcard needs additional practice.
    public boolean weak() {
        return "AGAIN".equals(rating) || "HARD".equals(rating);
    }

    public enum Rating {
        AGAIN, HARD, GOOD, EASY;

        // Return the review interval associated with this rating.
        public int days(int previous) {
            return switch (this) {
            case AGAIN -> 1;
            case HARD -> Math.max(2, previous / 2);
            case GOOD -> Math.min(180, Math.max(3, previous * 2));
            case EASY -> Math.min(180, Math.max(7, previous * 3));
            };
        }
    }
}
