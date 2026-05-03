package com.youzi.afe.engine.enums;

public enum NodeType {
    START("start"),
    APPROVE("approve"),
    CC("cc"),
    END("end"),
    CONDITION("condition");

    private final String value;

    NodeType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
