package com.tofudev.nori.model;

public class Lesson {
    private final long id;
    private final long courseId;
    private final int lessonNumber;
    private final String title;
    private final String description;
    private final boolean published;

    // Initialize lesson with the supplied values.
    public Lesson(long id, long courseId, int lessonNumber, String title, String description, boolean published) {
        this.id = id;
        this.courseId = courseId;
        this.lessonNumber = lessonNumber;
        this.title = title;
        this.description = description;
        this.published = published;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the course ID.
    public long getCourseId() {
        return courseId;
    }

    // Return the lesson number.
    public int getLessonNumber() {
        return lessonNumber;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }

    // Return the description.
    public String getDescription() {
        return description;
    }

    // Check whether published is true.
    public boolean isPublished() {
        return published;
    }

    // Return the short display label used by JavaFX controls.
    @Override
    public String toString() {
        return title;
    }
}
