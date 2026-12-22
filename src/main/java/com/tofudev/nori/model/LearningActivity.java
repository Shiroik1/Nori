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

    // Initialize learning activity with the supplied values.
    public LearningActivity(long id, long sectionId, String activityType, String title, String description,
            int estimatedMinutes, int sortOrder, boolean required) {
        this.id = id;
        this.sectionId = sectionId;
        this.activityType = activityType;
        this.title = title;
        this.description = description;
        this.estimatedMinutes = estimatedMinutes;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the section ID.
    public long getSectionId() {
        return sectionId;
    }

    // Return the activity type.
    public String getActivityType() {
        return activityType;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }

    // Return the description.
    public String getDescription() {
        return description;
    }

    // Return the estimated minutes.
    public int getEstimatedMinutes() {
        return estimatedMinutes;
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
