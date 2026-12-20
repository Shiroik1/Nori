package com.tofudev.nori.model;

import java.time.LocalDate;

public record Flashcard(long id, long studentId, String deck, String front, String back, String notes,
                        LocalDate due, int interval, String rating, int revision, int reviews) {
    public boolean dueOn(LocalDate date) { return !due.isAfter(date); }
    public boolean weak() { return "AGAIN".equals(rating) || "HARD".equals(rating); }

    public enum Rating {
        AGAIN, HARD, GOOD, EASY;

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
