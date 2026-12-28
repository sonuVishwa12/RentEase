package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.request.CreateManagerRequest;
import com.example.rentease_api.dto.request.UpdateManagerRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.UserResponse;
import com.example.rentease_api.service.UserService;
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

@RestController
@RequestMapping(ApiPaths.BASE + "/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<UserResponse> createManager(@Valid @RequestBody CreateManagerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createManager(request));
    }

    @GetMapping("/managers")
    @PreAuthorize("hasRole('OWNER')")
    public PageResponse<UserResponse> listManagers(Pageable pageable) {
        return userService.listManagers(pageable);
    }

    @PutMapping("/managers/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public UserResponse updateManager(@PathVariable Long id, @Valid @RequestBody UpdateManagerRequest request) {
        return userService.updateManager(id, request);
    }

    @DeleteMapping("/managers/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<Void> deleteManager(@PathVariable Long id) {
        userService.deleteManager(id);
        return ResponseEntity.noContent().build();
    }
}
