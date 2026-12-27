package com.example.rentease_api.dto.response.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        String month,                        // "2026-12"
        String previousMonth,                // "2026-11"
        MetricResponse buildings,
        MetricResponse rooms,
        MetricResponse currentTenants,
        MetricResponse paidAmount,           // billing month = this month, status PAID
        MetricResponse pendingAmount,        // billing month = this month, status PENDING
        MetricResponse paymentSuccessRate,   // paid / (paid + pending), in percent
        OccupancyResponse occupancy,
        List<PropertyOccupancy> properties) {

    public static DashboardSummaryResponse empty(String month, String previousMonth) {
        MetricResponse zero = MetricResponse.of(0, 0);
        return new DashboardSummaryResponse(month, previousMonth, zero, zero, zero, zero, zero, zero,
                new OccupancyResponse(0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO), List.of());
    }
}
