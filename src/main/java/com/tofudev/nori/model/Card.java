package com.tofudev.nori.model;

import java.math.BigDecimal;

public class Card {
    private long id;
    private long activityId;
    private String title;
    private BigDecimal estimatedMinutes;
    private int sortOrder;
    private boolean required;

    public Card(long id, long activityId, String title, BigDecimal estimatedMinutes, int sortOrder, boolean required) {
        this.id = id;
        this.activityId = activityId;
        this.title = title;
        this.estimatedMinutes = estimatedMinutes;
        this.sortOrder = sortOrder;
        this.required = required;
    }

    public long getId() {
        return id;
    }

    public long getActivityId() {
        return activityId;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public boolean isRequired() {
        return required;
    }
}
