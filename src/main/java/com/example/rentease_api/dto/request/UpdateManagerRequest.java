package com.example.rentease_api.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateManagerRequest(
        @Size(max = 100) String name,
        @Pattern(regexp = "^[0-9]{10}$", message = "must be 10 digits") String phone) {}
