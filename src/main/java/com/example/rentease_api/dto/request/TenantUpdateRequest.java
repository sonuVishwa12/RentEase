package com.example.rentease_api.dto.request;

import com.example.rentease_api.enums.TenantType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TenantUpdateRequest(
        @Size(max = 100) String name,
        @Pattern(regexp = "^[0-9]{10}$", message = "must be 10 digits") String phone,
        TenantType tenantType,
        @Min(1) Integer peopleCount,
        @PositiveOrZero BigDecimal monthlyRent) {}
