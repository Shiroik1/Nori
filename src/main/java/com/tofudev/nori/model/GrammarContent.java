package com.tofudev.nori.model;

public record GrammarContent(long cardId, String patternText, String meaning, String formation, String explanation)
        implements StudyContent {
}
