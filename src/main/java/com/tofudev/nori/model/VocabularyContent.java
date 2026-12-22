package com.tofudev.nori.model;

public record VocabularyContent(long cardId, String word, String reading, String meaning, String partOfSpeech,
        String audioPath) implements StudyContent {
}
