package com.tofudev.nori.model;

public class Course {
    private long id;
    private String code;
    private String title;
    private boolean selectable;

    // Initialize course with the supplied values.
    public Course(long id, String code, String title, boolean selectable) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.selectable = selectable;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the code.
    public String getCode() {
        return code;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }

    // Check whether selectable is true.
    public boolean isSelectable() {
        return selectable;
    }

    // Return the short display label used by JavaFX controls.
    @Override
    public String toString() {
        return title;
    }
}
