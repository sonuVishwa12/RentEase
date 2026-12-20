package com.example.rentease_api.dto.request;

import com.example.rentease_api.enums.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomRequest(
        @NotBlank @Size(max = 20) String roomNumber,
        @NotNull RoomType roomType) {}
