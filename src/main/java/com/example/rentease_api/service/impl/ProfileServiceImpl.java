package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.ProfileUpdateRequest;
import com.example.rentease_api.dto.response.ProfileResponse;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.TenantRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final AccessService accessService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse get() {
        return toResponse(loadCurrentUser());
    }

    @Override
    @Transactional
    public ProfileResponse update(ProfileUpdateRequest request) {
        User user = loadCurrentUser();
        user.setName(request.name().trim());
        if (request.phone() != null) {
            user.setPhone(request.phone());
        }
        if (request.newPassword() != null) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new BadRequestException("Current password is incorrect");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }
        return toResponse(userRepository.save(user));
    }

    private User loadCurrentUser() {
        return userRepository.findById(accessService.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private ProfileResponse toResponse(User user) {
        Long tenantId = null;
        if (user.getRole().getName() == RoleName.TENANT) {
            tenantId = tenantRepository.findByUserId(user.getId()).map(Tenant::getId).orElse(null);
        }
        return ProfileResponse.from(user, tenantId);
    }
}
