package com.example.rentease_api.dto.request;

import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(
        @NotNull PaymentType paymentType,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @Pattern(regexp = "^[0-9]{4}-(0[1-9]|1[0-2])$", message = "must be in yyyy-MM format") String billingMonth,
        @NotNull LocalDate dueDate,
        PaymentStatus status,
        LocalDate paymentDate,
        @Size(max = 100) String referenceNumber,
        @Size(max = 500) String notes) {}
