package com.tofudev.nori.model;

public class Section {
    private final long id;
    private final long lessonId;
    private final String sectionType;
    private final String title;
    private final int sortOrder;
    private final boolean required;

    // Initialize section with the supplied values.
    public Section(long id, long lessonId, String sectionType, String title, int sortOrder, boolean required) {
        this.id = id;
        this.lessonId = lessonId;
        this.sectionType = sectionType;
        this.title = title;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the lesson ID.
    public long getLessonId() {
        return lessonId;
    }

    // Return the section type.
    public String getSectionType() {
        return sectionType;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }

    // Return the sort order.
    public int getSortOrder() {
        return sortOrder;
    }

    // Check whether required is true.
    public boolean isRequired() {
        return required;
    }

    // Return the short display label used by JavaFX controls.
    @Override
    public String toString() {
        return title;
    }
}
