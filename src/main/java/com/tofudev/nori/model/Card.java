package com.tofudev.nori.model;

import java.math.BigDecimal;

public class Card {
    private long id;
    private long activityId;
    private String title;
    private BigDecimal estimatedMinutes;
    private int sortOrder;
    private boolean required;

    // Initialize card with the supplied values.
    public Card(long id, long activityId, String title, BigDecimal estimatedMinutes, int sortOrder, boolean required) {
        this.id = id;
        this.activityId = activityId;
        this.title = title;
        this.estimatedMinutes = estimatedMinutes;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    // Return the id.
    public long getId() {
        return id;
    }

    // Return the activity ID.
    public long getActivityId() {
        return activityId;
    }

    // Return the title.
    public String getTitle() {
        return title;
    }

    // Return the estimated minutes.
    public BigDecimal getEstimatedMinutes() {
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
}
