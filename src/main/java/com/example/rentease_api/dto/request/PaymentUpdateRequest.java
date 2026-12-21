package com.example.rentease_api.dto.request;

import com.example.rentease_api.enums.PaymentStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentUpdateRequest(
        @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        LocalDate dueDate,
        PaymentStatus status,
        LocalDate paymentDate,
        @Size(max = 100) String referenceNumber,
        @Size(max = 500) String notes) {}
