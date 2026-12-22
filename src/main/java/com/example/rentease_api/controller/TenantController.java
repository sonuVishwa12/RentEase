package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.request.MoveOutRequest;
import com.example.rentease_api.dto.request.TenantCreateRequest;
import com.example.rentease_api.dto.request.TenantUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.TenantResponse;
import com.example.rentease_api.enums.TenancyStatus;
import com.example.rentease_api.service.TenantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.BASE + "/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<TenantResponse.Created> create(@Valid @RequestBody TenantCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public PageResponse<TenantResponse.ListItem> list(@RequestParam(required = false) Long buildingId,
                                                      @RequestParam(required = false) TenancyStatus status,
                                                      Pageable pageable) {
        return tenantService.list(buildingId, status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','TENANT')")
    public TenantResponse.Detail get(@PathVariable Long id) {
        return tenantService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','TENANT')")
    public TenantResponse.Detail update(@PathVariable Long id, @Valid @RequestBody TenantUpdateRequest request) {
        return tenantService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tenantService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/move-out")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public TenantResponse.MoveOut moveOut(@PathVariable Long id, @Valid @RequestBody MoveOutRequest request) {
        return tenantService.moveOut(id, request);
    }
}
