package com.example.rentease_api.dto.response.dashboard;

import java.math.BigDecimal;

public record TrendPoint(String label, BigDecimal paid, BigDecimal pending) {
}
