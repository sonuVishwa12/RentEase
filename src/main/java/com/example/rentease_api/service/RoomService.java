package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.RoomRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.RoomResponse;
import com.example.rentease_api.enums.RoomStatus;
import org.springframework.data.domain.Pageable;

public interface RoomService {
    RoomResponse create(Long buildingId, RoomRequest request);
    PageResponse<RoomResponse> list(Long buildingId, RoomStatus status, Pageable pageable);
    RoomResponse get(Long id);
    RoomResponse update(Long id, RoomRequest request);
    void delete(Long id);
}
