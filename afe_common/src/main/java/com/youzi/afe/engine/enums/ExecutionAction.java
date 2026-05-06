package com.youzi.afe.engine.enums;

public enum ExecutionAction {
    START("start"),
    COMPLETE("complete"),
    REJECT("reject"),
    CANCEL("cancel"),
    WITHDRAW("withdraw"),
    TRANSFER("transfer"),
    DELEGATE("delegate"),
    ADD_SIGN("add_sign"),
    REMOVE_SIGN("remove_sign"),
    URGE("urge"),
    TIMEOUT_COMPLETE("timeout_complete"),
    TIMEOUT_REJECT("timeout_reject"),
    SUSPEND("suspend"),
    RESUME("resume"),
    TERMINATE("terminate"),
    MIGRATE("migrate"),
    CC("cc");

    private final String value;

    ExecutionAction(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
