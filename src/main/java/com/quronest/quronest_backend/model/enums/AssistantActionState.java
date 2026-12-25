package com.quronest.quronest_backend.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum AssistantActionState {
    RUNNING,
    COMPLETED,
    FAILED;

    @JsonCreator
    public static AssistantActionState fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return AssistantActionState.valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toValue() {
        return this.name().toLowerCase();
    }
}
