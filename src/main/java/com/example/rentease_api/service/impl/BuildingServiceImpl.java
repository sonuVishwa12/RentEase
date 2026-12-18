package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.BuildingRequest;
import com.example.rentease_api.dto.response.BuildingResponse;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.repository.BuildingRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.security.CustomUserDetails;
import com.example.rentease_api.service.BuildingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuildingServiceImpl implements BuildingService {

    private final BuildingRepository buildingRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @Override
    @Transactional
    public BuildingResponse create(BuildingRequest request) {
        User owner = userRepository.getReferenceById(accessService.currentUserId());
        Building building = Building.builder()
                .owner(owner)
                .name(request.name().trim())
                .location(request.location().trim())
                .build();
        return BuildingResponse.from(buildingRepository.save(building));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BuildingResponse> list(Pageable pageable) {
        CustomUserDetails me = accessService.currentUser();
        Page<Building> page = me.getRole() == RoleName.OWNER
                ? buildingRepository.findByOwnerId(me.getId(), pageable)
                : buildingRepository.findAssignedToManager(me.getId(), pageable);
        return PageResponse.of(page.map(BuildingResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public BuildingResponse get(Long id) {
        return BuildingResponse.from(accessService.requireBuildingAccess(id));
    }
}
