package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.CreateManagerRequest;
import com.example.rentease_api.dto.response.UserResponse;

public interface UserService {
    UserResponse createManager(CreateManagerRequest request);
}
