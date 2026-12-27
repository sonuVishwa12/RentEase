package com.example.rentease_api.dto.response.dashboard;

import java.math.BigDecimal;

public record OccupancyResponse(long totalRooms, long occupiedRooms, long vacantRooms,
                                BigDecimal occupancyRate, BigDecimal previousOccupancyRate) {
}
