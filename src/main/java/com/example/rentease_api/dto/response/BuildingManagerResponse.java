package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.BuildingManager;
import com.example.rentease_api.entity.User;

import java.time.LocalDateTime;

public record BuildingManagerResponse(Long id, Long buildingId, Long managerId, String managerName,
                                      String email, String phone, LocalDateTime assignedAt) {
    public static BuildingManagerResponse from(BuildingManager bm) {
        User m = bm.getManager();
        return new BuildingManagerResponse(bm.getId(), bm.getBuilding().getId(), m.getId(),
                m.getName(), m.getEmail(), m.getPhone(), bm.getAssignedAt());
    }
}
