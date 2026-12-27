package com.example.rentease_api.dto.response.dashboard;

import java.math.BigDecimal;

public record PropertyOccupancy(Long buildingId, String name, String location,
                                long totalRooms, long occupiedRooms, long vacantRooms,
                                BigDecimal occupancyRate) {
}
