package com.example.rentease_api.dto.response.dashboard;

import java.math.BigDecimal;

public record MetricResponse(BigDecimal value, BigDecimal previous) {
    public static MetricResponse of(long value, long previous) {
        return new MetricResponse(BigDecimal.valueOf(value), BigDecimal.valueOf(previous));
    }

    public static MetricResponse of(BigDecimal value, BigDecimal previous) {
        return new MetricResponse(value, previous);
    }
}
