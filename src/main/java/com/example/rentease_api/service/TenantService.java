package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.MoveOutRequest;
import com.example.rentease_api.dto.request.TenantCreateRequest;
import com.example.rentease_api.dto.request.TenantUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.TenantResponse;
import com.example.rentease_api.enums.TenancyStatus;
import org.springframework.data.domain.Pageable;

public interface TenantService {
    TenantResponse.Created create(TenantCreateRequest request);
    PageResponse<TenantResponse.ListItem> list(Long buildingId, TenancyStatus status, Pageable pageable);
    TenantResponse.Detail get(Long id);
    TenantResponse.Detail update(Long id, TenantUpdateRequest request);
    void delete(Long id);
    TenantResponse.MoveOut moveOut(Long id, MoveOutRequest request);
}
