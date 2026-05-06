package com.youzi.afe.engine.enums;

public enum InstanceStatus {
    RUNNING("running"),
    SUSPENDED("suspended"),
    APPROVED("approved"),
    REJECTED("rejected"),
    CANCELED("canceled"),
    TERMINATED("terminated");

    private final String value;

    InstanceStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
