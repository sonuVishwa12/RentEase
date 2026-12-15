package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.LoginRequest;
import com.example.rentease_api.dto.request.RegisterRequest;
import com.example.rentease_api.dto.response.AuthResponse;
import com.example.rentease_api.dto.response.UserResponse;

public interface AuthService {
    UserResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}
