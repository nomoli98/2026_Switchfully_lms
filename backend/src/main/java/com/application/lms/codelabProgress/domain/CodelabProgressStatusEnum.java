package com.application.lms.codelabProgress.domain;

public enum CodelabProgressStatusEnum {
    NOT_STARTED("not started"),
    BUSY("busy"),
    TESTING("testing"),
    REFACTORING("refactoring"),
    STUCK("stuck"),
    FEEDBACK_NEEDED("feedback needed"),
    DONE("done");

    private final String label;

    CodelabProgressStatusEnum(String s) {
        this.label = s;
    }

    public String getLabel() {
        return label;
    }
}
