package com.tofudev.nori.model;

public record ReadingContent(long cardId, String passage, String readingSupport, String translation)
        implements StudyContent {
}
