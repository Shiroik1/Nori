package com.tofudev.nori.model;

public class PracticeQuestion {
    private final long cardId;
    private final long targetLearningCardId;
    private final String questionText;
    private final String explanation;

    // Initialize practice question with the supplied values.
    public PracticeQuestion(long cardId, long targetLearningCardId, String questionText, String explanation) {
        this.cardId = cardId;
        this.targetLearningCardId = targetLearningCardId;
        this.questionText = questionText;
        this.explanation = explanation;
    }

    // Return the card ID.
    public long getCardId() {
        return cardId;
    }

    // Return the target learning card ID.
    public long getTargetLearningCardId() {
        return targetLearningCardId;
    }

    // Return the question text.
    public String getQuestionText() {
        return questionText;
    }

    // Return the explanation.
    public String getExplanation() {
        return explanation;
    }
}
