package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.UserStatus;

import java.time.LocalDateTime;

public record ProfileResponse(Long id, String name, String email, String phone, RoleName role,
                              UserStatus status, Long tenantId, LocalDateTime createdAt) {
    public static ProfileResponse from(User u, Long tenantId) {
        return new ProfileResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                u.getRole().getName(), u.getStatus(), tenantId, u.getCreatedAt());
    }
}
