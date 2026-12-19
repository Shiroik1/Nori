package com.tofudev.nori.model;

public class Course {
    private long id;
    private String code;
    private String title;
    private boolean selectable;

    public Course(long id, String code, String title, boolean selectable) {
        this.id = id;
        this.code = code;
        this.title = title;
        this.selectable = selectable;
    }

    public long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public boolean isSelectable() {
        return selectable;
    }

    @Override
    public String toString(){
        return title;
    }
}
