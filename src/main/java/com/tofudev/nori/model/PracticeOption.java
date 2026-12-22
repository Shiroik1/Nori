package com.tofudev.nori.model;

public class PracticeOption {
    private final long id;
    private final long practiceCardId;
    private final String optionText;
    private final boolean correct;

    // Initialize practice option with the supplied values.
    public PracticeOption(long id, long practiceCardId, String optionText, boolean correct) {
        this.id = id;
        this.practiceCardId = practiceCardId;
        this.optionText = optionText;
        this.correct = correct;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the practice card ID.
    public long getPracticeCardId() {
        return practiceCardId;
    }

    // Return the option text.
    public String getOptionText() {
        return optionText;
    }

    // Check whether correct is true.
    public boolean isCorrect() {
        return correct;
    }
}
