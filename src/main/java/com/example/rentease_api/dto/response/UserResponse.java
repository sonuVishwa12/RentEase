package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.UserStatus;

public record UserResponse(Long id, String name, String email, String phone, RoleName role, UserStatus status) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                u.getRole().getName(), u.getStatus());
    }
}
