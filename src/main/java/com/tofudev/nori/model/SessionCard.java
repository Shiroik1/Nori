package com.tofudev.nori.model;

import java.util.List;

// A question retains its source material for passage and audio replay.
public record SessionCard(Card card, StudyContent content, List<CardExample> examples,
        PracticeQuestion practiceQuestion, List<PracticeOption> options) {
    // Copy example and option lists so session cards retain their own immutable data.
    public SessionCard {
        examples = List.copyOf(examples);
        options = List.copyOf(options);
    }

    // Return the card.
    public Card getCard() {
        return card;
    }

    // Return the practice question.
    public PracticeQuestion getPracticeQuestion() {
        return practiceQuestion;
    }

    // Return the options.
    public List<PracticeOption> getOptions() {
        return options;
    }

    // Check whether practice is true.
    public boolean isPractice() {
        return practiceQuestion != null;
    }
}
