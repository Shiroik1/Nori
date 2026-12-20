package com.tofudev.nori.model;

public class PracticeQuestion {
    private final long cardId;
    private final long targetLearningCardId;
    private final String questionText;
    private final String explanation;

    public PracticeQuestion(long cardId, long targetLearningCardId, String questionText, String explanation) {
        this.cardId = cardId;
        this.targetLearningCardId = targetLearningCardId;
        this.questionText = questionText;
        this.explanation = explanation;
    }

    public long getCardId() {
        return cardId;
    }

    public long getTargetLearningCardId() {
        return targetLearningCardId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public String getExplanation() {
        return explanation;
    }
}
