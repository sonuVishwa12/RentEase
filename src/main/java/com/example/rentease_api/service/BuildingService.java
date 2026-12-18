package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.BuildingRequest;
import com.example.rentease_api.dto.response.BuildingResponse;
import com.example.rentease_api.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface BuildingService {
    BuildingResponse create(BuildingRequest request);
    PageResponse<BuildingResponse> list(Pageable pageable);
    BuildingResponse get(Long id);
}
