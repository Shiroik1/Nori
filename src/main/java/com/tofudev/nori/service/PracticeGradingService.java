package com.tofudev.nori.service;

import com.tofudev.nori.model.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PracticeGradingService {
    // Validate the submitted input before further processing.
    public void validate(PracticeQuestion question, List<PracticeOption> options) {
        if (question == null || question.getQuestionText() == null || question.getQuestionText().isBlank()
                || options.size() != 4 || options.stream().filter(PracticeOption::isCorrect).count() != 1) {
            throw new IllegalStateException("A practice question needs four options and one correct answer.");
        }
        Set<Long> ids = new HashSet<>();
        Set<String> texts = new HashSet<>();
        for (PracticeOption option : options) {
            if (option.getPracticeCardId() != question.getCardId() || option.getOptionText() == null
                    || option.getOptionText().isBlank() || !ids.add(option.getId())
                    || !texts.add(option.getOptionText().strip())) {
                throw new IllegalStateException("Invalid or duplicate practice option.");
            }
        }
    }

    // Validate the selected option and return its grading result.
    public PracticeOption grade(SessionCard card, long optionId) {
        if (card == null || !card.isPractice())
            throw new IllegalStateException("Not a practice question.");
        validate(card.getPracticeQuestion(), card.getOptions());
        return card.getOptions().stream().filter(option -> option.getId() == optionId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Choose an option from this question."));
    }
}
