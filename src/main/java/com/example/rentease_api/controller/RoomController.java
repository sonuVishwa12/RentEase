package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.request.RoomRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.RoomResponse;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.service.RoomService;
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
@RequestMapping(ApiPaths.BASE)
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @PostMapping("/buildings/{buildingId}/rooms")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<RoomResponse> create(@PathVariable Long buildingId,
                                               @Valid @RequestBody RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.create(buildingId, request));
    }

    @GetMapping("/buildings/{buildingId}/rooms")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public PageResponse<RoomResponse> list(@PathVariable Long buildingId,
                                           @RequestParam(required = false) RoomStatus status,
                                           Pageable pageable) {
        return roomService.list(buildingId, status, pageable);
    }

    @GetMapping("/rooms/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','TENANT')")
    public RoomResponse get(@PathVariable Long id) {
        return roomService.get(id);
    }

    @PutMapping("/rooms/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @DeleteMapping("/rooms/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
