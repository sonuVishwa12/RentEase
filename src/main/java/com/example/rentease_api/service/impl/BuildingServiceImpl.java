package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.AssignManagerRequest;
import com.example.rentease_api.dto.request.BuildingRequest;
import com.example.rentease_api.dto.response.BuildingManagerResponse;
import com.example.rentease_api.dto.response.BuildingResponse;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.BuildingManager;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.BuildingManagerRepository;
import com.example.rentease_api.repository.BuildingRepository;
import com.example.rentease_api.repository.RoomRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.security.CustomUserDetails;
import com.example.rentease_api.service.BuildingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BuildingServiceImpl implements BuildingService {

    private final BuildingRepository buildingRepository;
    private final BuildingManagerRepository buildingManagerRepository;
    private final RoomRepository roomRepository;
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
                .imageBase64(request.imageBase64())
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
        return BuildingResponse.from(accessService.requireBuildingView(id));
    }

    @Override
    @Transactional
    public BuildingResponse update(Long id, BuildingRequest request) {
        Building building = accessService.requireBuildingOwner(id);
        building.setName(request.name().trim());
        building.setLocation(request.location().trim());
        if (request.imageBase64() != null) {
            building.setImageBase64(request.imageBase64());
        }
        return BuildingResponse.from(buildingRepository.save(building));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Building building = accessService.requireBuildingOwner(id);
        if (roomRepository.existsByBuildingId(id)) {
            throw new ConflictException("Building still has rooms; delete the rooms first");
        }
        buildingRepository.delete(building);
    }

    @Override
    @Transactional
    public BuildingManagerResponse assignManager(Long buildingId, AssignManagerRequest request) {
        Building building = accessService.requireBuildingOwner(buildingId);
        User manager = userRepository.findById(request.managerId())
                .orElseThrow(() -> new ResourceNotFoundException("Manager not found"));
        if (manager.getRole().getName() != RoleName.MANAGER) {
            throw new BadRequestException("User is not a manager");
        }
        if (buildingManagerRepository.existsByBuildingIdAndManagerId(buildingId, manager.getId())) {
            throw new ConflictException("Manager is already assigned to this building");
        }
        BuildingManager link = BuildingManager.builder()
                .building(building)
                .manager(manager)
                .assignedAt(LocalDateTime.now())
                .build();
        return BuildingManagerResponse.from(buildingManagerRepository.save(link));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BuildingManagerResponse> listManagers(Long buildingId) {
        accessService.requireBuildingOwner(buildingId);
        return buildingManagerRepository.findByBuildingId(buildingId).stream()
                .map(BuildingManagerResponse::from).toList();
    }

    @Override
    @Transactional
    public void removeManager(Long buildingId, Long managerId) {
        accessService.requireBuildingOwner(buildingId);
        BuildingManager link = buildingManagerRepository.findByBuildingIdAndManagerId(buildingId, managerId)
                .orElseThrow(() -> new ResourceNotFoundException("This manager is not assigned to the building"));
        buildingManagerRepository.delete(link);
    }
}
