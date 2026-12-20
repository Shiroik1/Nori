package com.tofudev.nori.model;

import java.util.List;

// A question retains its source material for passage and audio replay.
public record SessionCard(Card card, StudyContent content, List<CardExample> examples,
                          PracticeQuestion practiceQuestion, List<PracticeOption> options) {
    public SessionCard {
        examples = List.copyOf(examples);
        options = List.copyOf(options);
    }

    public Card getCard() { return card; }
    public PracticeQuestion getPracticeQuestion() { return practiceQuestion; }
    public List<PracticeOption> getOptions() { return options; }
    public boolean isPractice() { return practiceQuestion != null; }
}
