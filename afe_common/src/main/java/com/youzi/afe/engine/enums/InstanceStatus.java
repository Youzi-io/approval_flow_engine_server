package com.youzi.afe.engine.enums;

public enum InstanceStatus {
    RUNNING("running"),
    APPROVED("approved"),
    REJECTED("rejected"),
    CANCELED("canceled");

    private final String value;

    InstanceStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
