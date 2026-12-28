package com.example.rentease_api.entity;

import com.example.rentease_api.enums.RoomType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoomTypeConverter implements AttributeConverter<RoomType, String> {

    @Override
    public String convertToDatabaseColumn(RoomType type) {
        return type == null ? null : type.getValue();
    }

    @Override
    public RoomType convertToEntityAttribute(String value) {
        return value == null ? null : RoomType.fromValue(value);
    }
}
