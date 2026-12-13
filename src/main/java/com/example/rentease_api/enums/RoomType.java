package com.example.rentease_api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RoomType {
    ONE_BHK("1_BHK"),
    TWO_BHK("2_BHK"),
    THREE_BHK("3_BHK");

    private final String value;

    RoomType(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static RoomType fromValue(String value) {
        for (RoomType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Invalid room type: " + value);
    }
}
