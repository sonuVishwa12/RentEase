package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.AssignManagerRequest;
import com.example.rentease_api.dto.request.BuildingRequest;
import com.example.rentease_api.dto.response.BuildingManagerResponse;
import com.example.rentease_api.dto.response.BuildingResponse;
import com.example.rentease_api.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface BuildingService {
    BuildingResponse create(BuildingRequest request);
    PageResponse<BuildingResponse> list(Pageable pageable);
    BuildingResponse get(Long id);
    BuildingResponse update(Long id, BuildingRequest request);
    void delete(Long id);
    BuildingManagerResponse assignManager(Long buildingId, AssignManagerRequest request);
    List<BuildingManagerResponse> listManagers(Long buildingId);
    void removeManager(Long buildingId, Long managerId);
}
