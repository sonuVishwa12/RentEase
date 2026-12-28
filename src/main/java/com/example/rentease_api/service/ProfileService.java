package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.ProfileUpdateRequest;
import com.example.rentease_api.dto.response.ProfileResponse;

public interface ProfileService {
    ProfileResponse get();
    ProfileResponse update(ProfileUpdateRequest request);
}
