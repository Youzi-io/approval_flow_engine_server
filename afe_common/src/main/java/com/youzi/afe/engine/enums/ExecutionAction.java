package com.youzi.afe.engine.enums;

public enum ExecutionAction {
    START("start"),
    COMPLETE("complete"),
    REJECT("reject"),
    CANCEL("cancel"),
    DELEGATE("delegate");

    private final String value;

    ExecutionAction(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
