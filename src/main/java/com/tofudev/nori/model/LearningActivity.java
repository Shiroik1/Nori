package com.tofudev.nori.model;

public class LearningActivity {
    private final long id;
    private final long sectionId;
    private final String activityType;
    private final String title;
    private final String description;
    private final int estimatedMinutes;
    private final int sortOrder;
    private final boolean required;

    public LearningActivity(long id, long sectionId, String activityType, String title, String description, int estimatedMinutes, int sortOrder, boolean required) {
        this.id = id;
        this.sectionId = sectionId;
        this.activityType = activityType;
        this.title = title;
        this.description = description;
        this.estimatedMinutes = estimatedMinutes;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    public long getId() {
        return id;
    }

    public long getSectionId() {
        return sectionId;
    }

    public String getActivityType() {
        return activityType;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getEstimatedMinutes() {
        return estimatedMinutes;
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
