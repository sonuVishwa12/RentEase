package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.LoginRequest;
import com.example.rentease_api.dto.request.RegisterRequest;
import com.example.rentease_api.dto.response.AuthResponse;
import com.example.rentease_api.dto.response.UserResponse;
import com.example.rentease_api.entity.Role;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.UserStatus;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.UnauthorizedException;
import com.example.rentease_api.repository.RoleRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.JwtService;
import com.example.rentease_api.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }
        Role ownerRole = roleRepository.findByName(RoleName.OWNER)
                .orElseThrow(() -> new IllegalStateException("Roles are not seeded"));

        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(ownerRole)
                .status(UserStatus.ACTIVE)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is inactive");
        }
        return new AuthResponse(jwtService.generateToken(user), "Bearer",
                jwtService.getExpirationSeconds(), AuthResponse.UserSummary.from(user));
    }
}
