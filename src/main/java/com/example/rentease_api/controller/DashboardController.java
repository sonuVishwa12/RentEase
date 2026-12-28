package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.response.dashboard.DashboardSummaryResponse;
import com.example.rentease_api.dto.response.dashboard.TrendPoint;
import com.example.rentease_api.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.BASE + "/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public DashboardSummaryResponse summary() {
        return dashboardService.summary();
    }

    /** view = month (each day of this month) or monthly (the last N months). */
    @GetMapping("/payment-trend")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public List<TrendPoint> paymentTrend(@RequestParam(defaultValue = "monthly") String view,
                                         @RequestParam(defaultValue = "6") int months) {
        return dashboardService.paymentTrend(view, months);
    }
}
