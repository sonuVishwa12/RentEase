package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.Building;

public record BuildingResponse(Long id, String name, String location, Long ownerId, String imageBase64) {
    public static BuildingResponse from(Building b) {
        return new BuildingResponse(b.getId(), b.getName(), b.getLocation(), b.getOwner().getId(), b.getImageBase64());
    }
}
