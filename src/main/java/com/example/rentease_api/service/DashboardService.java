package com.example.rentease_api.service;

import com.example.rentease_api.dto.response.dashboard.DashboardSummaryResponse;
import com.example.rentease_api.dto.response.dashboard.TrendPoint;

import java.util.List;

public interface DashboardService {
    DashboardSummaryResponse summary();

    List<TrendPoint> paymentTrend(String view, int months);
}
