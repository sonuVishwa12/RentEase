package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.MoveOutRequest;
import com.example.rentease_api.dto.request.TenantCreateRequest;
import com.example.rentease_api.dto.request.TenantUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.TenantResponse;
import com.example.rentease_api.entity.Role;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.RoomStatus;
import com.example.rentease_api.enums.TenancyStatus;
import com.example.rentease_api.enums.UserStatus;
import com.example.rentease_api.exception.AccessDeniedException;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.PaymentRepository;
import com.example.rentease_api.repository.RoleRepository;
import com.example.rentease_api.repository.RoomRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.repository.TenantRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.security.CustomUserDetails;
import com.example.rentease_api.service.TenantService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {

    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TenantRepository tenantRepository;
    private final TenancyRepository tenancyRepository;
    private final PaymentRepository paymentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessService accessService;

    @Override
    @Transactional
    public TenantResponse.Created create(TenantCreateRequest request) {
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        accessService.requireBuildingAccess(room.getBuilding().getId());

        if (room.getStatus() != RoomStatus.AVAILABLE) {
            throw new ConflictException("Room " + room.getRoomNumber() + " is already occupied");
        }
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }

        Role tenantRole = roleRepository.findByName(RoleName.TENANT)
                .orElseThrow(() -> new IllegalStateException("Roles are not seeded"));
        User user = userRepository.save(User.builder()
                .name(request.name().trim())
                .email(email)
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(tenantRole)
                .status(UserStatus.ACTIVE)
                .build());

        Tenant tenant = tenantRepository.save(Tenant.builder()
                .user(user)
                .tenantType(request.tenantType())
                .build());

        Tenancy tenancy = tenancyRepository.save(Tenancy.builder()
                .tenant(tenant)
                .room(room)
                .peopleCount(request.peopleCount())
                .monthlyRent(request.monthlyRent())
                .depositAmount(request.depositAmount())
                .moveInDate(request.moveInDate())
                .status(TenancyStatus.ACTIVE)
                .build());

        room.setStatus(RoomStatus.OCCUPIED);

        return new TenantResponse.Created(tenant.getId(), tenancy.getId(), room.getId(), tenancy.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TenantResponse.ListItem> list(Long buildingId, TenancyStatus status, Pageable pageable) {
        List<Long> buildingIds;
        if (buildingId != null) {
            accessService.requireBuildingAccess(buildingId);
            buildingIds = List.of(buildingId);
        } else {
            buildingIds = accessService.accessibleBuildingIds();
        }
        if (buildingIds.isEmpty()) {
            return PageResponse.of(Page.empty(pageable));
        }
        TenancyStatus filter = status == null ? TenancyStatus.ACTIVE : status;
        return PageResponse.of(tenancyRepository
                .findByRoomBuildingIdInAndStatus(buildingIds, filter, pageable)
                .map(TenantResponse.ListItem::from));
    }

    @Override
    @Transactional(readOnly = true)
    public TenantResponse.Detail get(Long id) {
        Tenant tenant = accessService.requireTenantView(id);
        return TenantResponse.Detail.from(tenant, latestTenancy(id));
    }

    @Override
    @Transactional
    public TenantResponse.Detail update(Long id, TenantUpdateRequest request) {
        CustomUserDetails me = accessService.currentUser();
        boolean isTenant = me.getRole() == RoleName.TENANT;

        Tenant tenant = isTenant ? accessService.requireTenantView(id) : accessService.requireTenantAccess(id);

        if (isTenant && (request.tenantType() != null || request.peopleCount() != null || request.monthlyRent() != null)) {
            throw new AccessDeniedException("Tenants can only change their name and phone");
        }
        Tenancy tenancy = latestTenancy(id);
        User user = tenant.getUser();

        if (request.name() != null) user.setName(request.name().trim());
        if (request.phone() != null) user.setPhone(request.phone());
        if (request.tenantType() != null) tenant.setTenantType(request.tenantType());
        if (request.peopleCount() != null) tenancy.setPeopleCount(request.peopleCount());
        if (request.monthlyRent() != null) tenancy.setMonthlyRent(request.monthlyRent());

        return TenantResponse.Detail.from(tenant, tenancy);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Tenant tenant = accessService.requireTenantAccess(id);
        boolean hasActiveTenancy = tenancyRepository.findByTenantIdAndStatus(id, TenancyStatus.ACTIVE).isPresent();
        if (hasActiveTenancy && paymentRepository.existsByTenancyTenantId(id)) {
            throw new ConflictException("Active tenant has payment records; use move-out instead");
        }
        paymentRepository.deleteByTenancyTenantId(id);
        for (Tenancy tenancy : tenancyRepository.findByTenantId(id)) {
            if (tenancy.getStatus() == TenancyStatus.ACTIVE) {
                Room room = roomRepository.findByIdForUpdate(tenancy.getRoom().getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
                room.setStatus(RoomStatus.AVAILABLE);
            }
            tenancyRepository.delete(tenancy);
        }
        User user = tenant.getUser();
        tenantRepository.delete(tenant);
        userRepository.delete(user);
    }

    @Override
    @Transactional
    public TenantResponse.MoveOut moveOut(Long id, MoveOutRequest request) {
        accessService.requireTenantAccess(id);

        Tenancy tenancy = tenancyRepository.findByTenantIdAndStatus(id, TenancyStatus.ACTIVE)
                .orElseThrow(() -> new ConflictException("Tenant has no active tenancy"));

        if (request.moveOutDate().isBefore(tenancy.getMoveInDate())) {
            throw new BadRequestException("Move-out date cannot be before the move-in date");
        }

        Room room = roomRepository.findByIdForUpdate(tenancy.getRoom().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        tenancy.setMoveOutDate(request.moveOutDate());
        tenancy.setStatus(TenancyStatus.INACTIVE);
        room.setStatus(RoomStatus.AVAILABLE);

        return new TenantResponse.MoveOut(id, tenancy.getId(), room.getId(),
                tenancy.getStatus(), tenancy.getMoveOutDate(), room.getStatus());
    }

    private Tenancy latestTenancy(Long tenantId) {
        return tenancyRepository.findFirstByTenantIdOrderByIdDesc(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenancy not found"));
    }
}
