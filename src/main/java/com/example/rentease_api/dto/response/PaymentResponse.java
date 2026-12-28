package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.Payment;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponse(Long id, Long tenancyId, PaymentType paymentType, BigDecimal amount,
                              String billingMonth, LocalDate dueDate, LocalDate paymentDate,
                              PaymentStatus status, String referenceNumber, String notes, Long recordedBy) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getTenancy().getId(), p.getPaymentType(), p.getAmount(),
                p.getBillingMonth(), p.getDueDate(), p.getPaymentDate(), p.getStatus(),
                p.getReferenceNumber(), p.getNotes(), p.getRecordedBy().getId());
    }
}
