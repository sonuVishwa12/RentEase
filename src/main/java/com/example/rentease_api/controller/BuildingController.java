package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.request.AssignManagerRequest;
import com.example.rentease_api.dto.request.BuildingRequest;
import com.example.rentease_api.dto.response.BuildingManagerResponse;
import com.example.rentease_api.dto.response.BuildingResponse;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.service.BuildingService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.BASE + "/buildings")
@RequiredArgsConstructor
public class BuildingController {

    private final BuildingService buildingService;

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<BuildingResponse> create(@Valid @RequestBody BuildingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(buildingService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public PageResponse<BuildingResponse> list(Pageable pageable) {
        return buildingService.list(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','TENANT')")
    public BuildingResponse get(@PathVariable Long id) {
        return buildingService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public BuildingResponse update(@PathVariable Long id, @Valid @RequestBody BuildingRequest request) {
        return buildingService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        buildingService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/managers")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<BuildingManagerResponse> assignManager(@PathVariable Long id,
            @Valid @RequestBody AssignManagerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(buildingService.assignManager(id, request));
    }

    @GetMapping("/{id}/managers")
    @PreAuthorize("hasRole('OWNER')")
    public List<BuildingManagerResponse> listManagers(@PathVariable Long id) {
        return buildingService.listManagers(id);
    }

    @DeleteMapping("/{id}/managers/{managerId}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Void> removeManager(@PathVariable Long id, @PathVariable Long managerId) {
        buildingService.removeManager(id, managerId);
        return ResponseEntity.noContent().build();
    }
}
