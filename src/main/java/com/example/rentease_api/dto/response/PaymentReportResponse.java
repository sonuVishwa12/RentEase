package com.example.rentease_api.dto.response;

import com.example.rentease_api.entity.Payment;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PaymentReportResponse(Summary summary, List<Item> content,
                                    int page, int size, long totalElements, int totalPages) {

    public record Summary(BigDecimal totalPaid, BigDecimal totalPending, long count) {}

    public record Item(Long id, Long tenancyId, Long tenantId, String tenantName,
                       Long buildingId, String buildingName, String roomNumber,
                       PaymentType paymentType, BigDecimal amount, String billingMonth,
                       LocalDate dueDate, LocalDate paymentDate, PaymentStatus status, String referenceNumber) {
        public static Item from(Payment p) {
            Tenancy t = p.getTenancy();
            Room r = t.getRoom();
            return new Item(p.getId(), t.getId(), t.getTenant().getId(), t.getTenant().getUser().getName(),
                    r.getBuilding().getId(), r.getBuilding().getName(), r.getRoomNumber(),
                    p.getPaymentType(), p.getAmount(), p.getBillingMonth(), p.getDueDate(),
                    p.getPaymentDate(), p.getStatus(), p.getReferenceNumber());
        }
    }
}
