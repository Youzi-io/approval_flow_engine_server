package com.youzi.afe.engine.enums;

public enum TaskStatus {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    DELEGATED("delegated"),
    CANCELED("canceled");

    private final String value;

    TaskStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
