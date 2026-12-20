package com.tofudev.nori.model;

public class PracticeOption {
    private final long id;
    private final long practiceCardId;
    private final String optionText;
    private final boolean correct;

    public PracticeOption(long id, long practiceCardId, String optionText, boolean correct) {
        this.id = id;
        this.practiceCardId = practiceCardId;
        this.optionText = optionText;
        this.correct = correct;
    }

    public long getId() {
        return id;
    }

    public long getPracticeCardId() {
        return practiceCardId;
    }

    public String getOptionText() {
        return optionText;
    }

    public boolean isCorrect() {
        return correct;
    }
}
