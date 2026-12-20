package com.example.rentease_api.dto.request;

import com.example.rentease_api.enums.TenantType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TenantCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        @Pattern(regexp = "^[0-9]{10}$", message = "must be 10 digits") String phone,
        @NotBlank @Size(min = 8, max = 100)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "must contain a letter and a digit") String password,
        @NotNull TenantType tenantType,
        @NotNull Long roomId,
        @NotNull @Min(1) Integer peopleCount,
        @NotNull @PositiveOrZero BigDecimal monthlyRent,
        @NotNull @PositiveOrZero BigDecimal depositAmount,
        @NotNull LocalDate moveInDate) {}
