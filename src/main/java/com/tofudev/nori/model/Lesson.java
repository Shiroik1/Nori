package com.tofudev.nori.model;

public class Lesson {
    private final long id;
    private final long courseId;
    private final int lessonNumber;
    private final String title;
    private final String description;
    private final boolean published;

    public Lesson(long id, long courseId, int lessonNumber, String title, String description, boolean published) {
        this.id = id;
        this.courseId = courseId;
        this.lessonNumber = lessonNumber;
        this.title = title;
        this.description = description;
        this.published = published;
    }

    public long getId() {
        return id;
    }

    public long getCourseId() {
        return courseId;
    }

    public int getLessonNumber() {
        return lessonNumber;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isPublished() {
        return published;
    }

    @Override
    public String toString() {
        return title;
    }
}
