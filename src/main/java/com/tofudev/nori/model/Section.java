package com.tofudev.nori.model;

public class Section {
    private final long id;
    private final long lessonId;
    private final String sectionType;
    private final String title;
    private final int sortOrder;
    private final boolean required;

    public Section(long id, long lessonId, String sectionType, String title, int sortOrder, boolean required) {
        this.id = id;
        this.lessonId = lessonId;
        this.sectionType = sectionType;
        this.title = title;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    public long getId() {
        return id;
    }

    public long getLessonId() {
        return lessonId;
    }

    public String getSectionType() {
        return sectionType;
    }

    public String getTitle() {
        return title;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isRequired() {
        return required;
    }

    @Override
    public String toString() {
        return title;
    }
}
