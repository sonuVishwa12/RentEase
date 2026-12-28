package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.CreateManagerRequest;
import com.example.rentease_api.dto.request.UpdateManagerRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.UserResponse;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserResponse createManager(CreateManagerRequest request);
    PageResponse<UserResponse> listManagers(Pageable pageable);
    UserResponse updateManager(Long id, UpdateManagerRequest request);
    void deleteManager(Long id);
}
