package com.youzi.afe.engine.enums;

public enum MultiInstanceType {
    SEQUENTIAL("sequential"),
    PARALLEL("parallel"),
    OR("or");

    private final String value;

    MultiInstanceType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static boolean isMulti(String value) {
        return SEQUENTIAL.value.equals(value) || PARALLEL.value.equals(value) || OR.value.equals(value);
    }
}
