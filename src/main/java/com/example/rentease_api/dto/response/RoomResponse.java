package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.Room;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.enums.RoomType;

public record RoomResponse(Long id, Long buildingId, String roomNumber, RoomType roomType, RoomStatus status) {
    public static RoomResponse from(Room r) {
        return new RoomResponse(r.getId(), r.getBuilding().getId(), r.getRoomNumber(), r.getRoomType(), r.getStatus());
    }
}
