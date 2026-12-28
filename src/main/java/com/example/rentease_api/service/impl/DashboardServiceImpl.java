package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.response.dashboard.DashboardSummaryResponse;
import com.example.rentease_api.dto.response.dashboard.MetricResponse;
import com.example.rentease_api.dto.response.dashboard.OccupancyResponse;
import com.example.rentease_api.dto.response.dashboard.PropertyOccupancy;
import com.example.rentease_api.dto.response.dashboard.TrendPoint;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.enums.TenancyStatus;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.repository.BuildingRepository;
import com.example.rentease_api.repository.PaymentRepository;
import com.example.rentease_api.repository.RoomRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final AccessService accessService;
    private final BuildingRepository buildingRepository;
    private final RoomRepository roomRepository;
    private final TenancyRepository tenancyRepository;
    private final PaymentRepository paymentRepository;

    private record MonthTotals(BigDecimal paid, BigDecimal pending, long paidCount, long pendingCount) {}

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        List<Long> ids = accessService.accessibleBuildingIds();
        YearMonth month = YearMonth.now();
        YearMonth previous = month.minusMonths(1);
        if (ids.isEmpty()) {
            return DashboardSummaryResponse.empty(month.toString(), previous.toString());
        }

        LocalDateTime startOfMonth = month.atDay(1).atStartOfDay();
        LocalDate endOfPrevious = previous.atEndOfMonth();

        long buildings = ids.size();
        long buildingsBefore = buildingRepository.countByIdInAndCreatedAtBefore(ids, startOfMonth);

        long rooms = roomRepository.countByBuildingIdIn(ids);
        long roomsBefore = roomRepository.countByBuildingIdInAndCreatedAtBefore(ids, startOfMonth);
        long occupied = roomRepository.countByBuildingIdInAndStatus(ids, RoomStatus.OCCUPIED);

        long tenants = tenancyRepository.countByRoomBuildingIdInAndStatus(ids, TenancyStatus.ACTIVE);
        long tenantsBefore = tenancyRepository.countActiveOn(ids, endOfPrevious);

        MonthTotals now = totals(month.toString(), ids);
        MonthTotals before = totals(previous.toString(), ids);

        OccupancyResponse occupancy = new OccupancyResponse(rooms, occupied, rooms - occupied,
                rate(occupied, rooms), rate(tenantsBefore, roomsBefore));

        return new DashboardSummaryResponse(
                month.toString(), previous.toString(),
                MetricResponse.of(buildings, buildingsBefore),
                MetricResponse.of(rooms, roomsBefore),
                MetricResponse.of(tenants, tenantsBefore),
                MetricResponse.of(now.paid(), before.paid()),
                MetricResponse.of(now.pending(), before.pending()),
                MetricResponse.of(rate(now.paidCount(), now.paidCount() + now.pendingCount()),
                        rate(before.paidCount(), before.paidCount() + before.pendingCount())),
                occupancy,
                properties(ids));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrendPoint> paymentTrend(String view, int months) {
        List<Long> ids = accessService.accessibleBuildingIds();
        if (ids.isEmpty()) {
            return List.of();
        }
        return switch (view) {
            case "month" -> thisMonthByDay(ids);
            case "monthly" -> monthly(ids, months);
            default -> throw new BadRequestException("view must be 'month' or 'monthly'");
        };
    }

    // ---------- helpers ----------

    private MonthTotals totals(String month, List<Long> ids) {
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal pending = BigDecimal.ZERO;
        long paidCount = 0;
        long pendingCount = 0;
        for (Object[] row : paymentRepository.totalsForMonth(month, ids)) {
            PaymentStatus status = (PaymentStatus) row[0];
            long count = ((Number) row[1]).longValue();
            BigDecimal sum = new BigDecimal(row[2].toString());
            if (status == PaymentStatus.PAID) {
                paid = sum;
                paidCount = count;
            } else {
                pending = sum;
                pendingCount = count;
            }
        }
        return new MonthTotals(paid, pending, paidCount, pendingCount);
    }

    private BigDecimal rate(long part, long total) {
        if (total == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(part * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
    }

    private List<PropertyOccupancy> properties(List<Long> ids) {
        Map<Long, long[]> stats = new HashMap<>();
        for (Object[] r : roomRepository.roomStatsByBuilding(ids, RoomStatus.OCCUPIED)) {
            stats.put((Long) r[0], new long[]{((Number) r[1]).longValue(), ((Number) r[2]).longValue()});
        }
        return buildingRepository.findAllById(ids).stream()
                .sorted(Comparator.comparing(Building::getName, String.CASE_INSENSITIVE_ORDER))
                .map(b -> {
                    long[] s = stats.getOrDefault(b.getId(), new long[]{0, 0});
                    return new PropertyOccupancy(b.getId(), b.getName(), b.getLocation(),
                            s[0], s[1], s[0] - s[1], rate(s[1], s[0]));
                })
                .toList();
    }

    private List<TrendPoint> monthly(List<Long> ids, int months) {
        int n = Math.max(1, Math.min(months, 24));
        YearMonth to = YearMonth.now();
        YearMonth from = to.minusMonths(n - 1L);

        Map<String, BigDecimal[]> slots = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            slots.put(from.plusMonths(i).toString(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Object[] row : paymentRepository.monthlyTotals(from.toString(), to.toString(), ids)) {
            BigDecimal[] slot = slots.get((String) row[0]);
            if (slot == null) {
                continue;
            }
            BigDecimal sum = new BigDecimal(row[2].toString());
            if (row[1] == PaymentStatus.PAID) {
                slot[0] = sum;
            } else {
                slot[1] = sum;
            }
        }
        return slots.entrySet().stream()
                .map(e -> new TrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
    }

    private List<TrendPoint> thisMonthByDay(List<Long> ids) {
        YearMonth month = YearMonth.now();
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();

        Map<LocalDate, BigDecimal> paid = toMap(paymentRepository.paidPerDay(PaymentStatus.PAID, first, last, ids));
        Map<LocalDate, BigDecimal> pending = toMap(paymentRepository.pendingPerDay(PaymentStatus.PENDING, month.toString(), ids));

        List<TrendPoint> points = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(last); d = d.plusDays(1)) {
            points.add(new TrendPoint(d.toString(), paid.getOrDefault(d, BigDecimal.ZERO), pending.getOrDefault(d, BigDecimal.ZERO)));
        }
        return points;
    }

    private Map<LocalDate, BigDecimal> toMap(List<Object[]> rows) {
        Map<LocalDate, BigDecimal> map = new HashMap<>();
        for (Object[] r : rows) {
            map.put((LocalDate) r[0], new BigDecimal(r[1].toString()));
        }
        return map;
    }
}
