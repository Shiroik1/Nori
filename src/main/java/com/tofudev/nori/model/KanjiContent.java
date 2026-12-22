package com.tofudev.nori.model;

public record KanjiContent(long cardId, String characterText, String meanings, String onyomi, String kunyomi,
        Integer strokeCount) implements StudyContent {
}
