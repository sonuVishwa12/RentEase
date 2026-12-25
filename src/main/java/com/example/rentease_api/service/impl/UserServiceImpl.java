package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.CreateManagerRequest;
import com.example.rentease_api.dto.request.UpdateManagerRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.UserResponse;
import com.example.rentease_api.entity.Role;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.UserStatus;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.BuildingManagerRepository;
import com.example.rentease_api.repository.RoleRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BuildingManagerRepository buildingManagerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse createManager(CreateManagerRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }
        Role role = roleRepository.findByName(RoleName.MANAGER)
                .orElseThrow(() -> new IllegalStateException("Roles are not seeded"));

        User manager = User.builder()
                .name(request.name().trim())
                .email(email)
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();
        return UserResponse.from(userRepository.save(manager));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listManagers(Pageable pageable) {
        return PageResponse.of(userRepository.findByRoleName(RoleName.MANAGER, pageable)
                .map(UserResponse::from));
    }

    @Override
    @Transactional
    public UserResponse updateManager(Long id, UpdateManagerRequest request) {
        User manager = findManager(id);
        if (request.name() != null) manager.setName(request.name().trim());
        if (request.phone() != null) manager.setPhone(request.phone());
        return UserResponse.from(userRepository.save(manager));
    }

    @Override
    @Transactional
    public void deleteManager(Long id) {
        User manager = findManager(id);
        if (!buildingManagerRepository.findBuildingIdsByManagerId(id).isEmpty()) {
            throw new ConflictException("Manager is assigned to buildings; remove assignments first");
        }
        userRepository.delete(manager);
    }

    private User findManager(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Manager not found"));
        if (user.getRole().getName() != RoleName.MANAGER) {
            throw new BadRequestException("User is not a manager");
        }
        return user;
    }
}
