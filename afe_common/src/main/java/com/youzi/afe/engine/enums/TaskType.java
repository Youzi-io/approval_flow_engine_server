package com.youzi.afe.engine.enums;

public enum TaskType {
    NORMAL("normal"),
    MULTI_PARENT("multi_parent"),
    ADD_SIGN("add_sign"),
    DELEGATE("delegate"),
    CC("cc");

    private final String value;

    TaskType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
