package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;

public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserSummary user) {

    public record UserSummary(Long id, String name, String email, RoleName role) {
        public static UserSummary from(User u) {
            return new UserSummary(u.getId(), u.getName(), u.getEmail(), u.getRole().getName());
        }
    }
}
