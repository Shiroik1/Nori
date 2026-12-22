package com.tofudev.nori.model;

public record ListeningContent(long cardId, String audioPath, String transcript, String translation)
        implements StudyContent {
}
