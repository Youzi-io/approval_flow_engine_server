package com.youzi.afe.engine.enums;

public enum TaskStatus {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    WITHDRAWN("withdrawn"),
    DELEGATED("delegated"),
    CANCELED("canceled"),
    CC_UNREAD("cc_unread"),
    CC_READ("cc_read");

    private final String value;

    TaskStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
