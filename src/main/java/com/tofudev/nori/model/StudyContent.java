package com.tofudev.nori.model;

public interface StudyContent {
    // Return the recording path for this content when available.
    default String audioPath() {
        return null;
    }
}
