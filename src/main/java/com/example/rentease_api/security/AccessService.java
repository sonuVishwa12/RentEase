package com.example.rentease_api.security;

import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.exception.AccessDeniedException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.exception.UnauthorizedException;
import com.example.rentease_api.repository.BuildingManagerRepository;
import com.example.rentease_api.repository.BuildingRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccessService {

    private final BuildingRepository buildingRepository;
    private final BuildingManagerRepository buildingManagerRepository;
    private final TenantRepository tenantRepository;
    private final TenancyRepository tenancyRepository;

    public CustomUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails user)) {
            throw new UnauthorizedException("Not logged in");
        }
        return user;
    }

    public Long currentUserId() {
        return currentUser().getId();
    }

    /** Owner of this building only. */
    public Building requireBuildingOwner(Long buildingId) {
        Building building = findBuilding(buildingId);
        if (!building.getOwner().getId().equals(currentUserId())) {
            throw new AccessDeniedException("This building does not belong to you");
        }
        return building;
    }

    /** Owner of this building, or a manager assigned to it. */
    public Building requireBuildingAccess(Long buildingId) {
        Building building = findBuilding(buildingId);
        Long userId = currentUserId();
        boolean isOwner = building.getOwner().getId().equals(userId);
        boolean isAssignedManager = buildingManagerRepository.existsByBuildingIdAndManagerId(buildingId, userId);
        if (!isOwner && !isAssignedManager) {
            throw new AccessDeniedException("You do not have access to this building");
        }
        return building;
    }

    /** Ids of every building the current Owner owns or the current Manager is assigned to. */
    public List<Long> accessibleBuildingIds() {
        CustomUserDetails me = currentUser();
        return me.getRole() == RoleName.OWNER
                ? buildingRepository.findIdsByOwnerId(me.getId())
                : buildingManagerRepository.findBuildingIdsByManagerId(me.getId());
    }

    /** Owner or Manager: the tenant must have lived in one of my buildings. */
    public Tenant requireTenantAccess(Long tenantId) {
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));
        Set<Long> accessible = new HashSet<>(accessibleBuildingIds());
        boolean allowed = tenancyRepository.findBuildingIdsByTenantId(tenantId).stream()
                .anyMatch(accessible::contains);
        if (!allowed) {
            throw new AccessDeniedException("This tenant is not in one of your buildings");
        }
        return tenant;
    }

    /** Read access: a tenant sees only their own record; Owner and Manager follow the building rules. */
    public Tenant requireTenantView(Long tenantId) {
        CustomUserDetails me = currentUser();
        if (me.getRole() == RoleName.TENANT) {
            Tenant tenant = tenantRepository.findById(tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));
            if (!tenant.getUser().getId().equals(me.getId())) {
                throw new AccessDeniedException("You can only access your own data");
            }
            return tenant;
        }
        return requireTenantAccess(tenantId);
    }

    public Building requireBuildingView(Long buildingId) {
        CustomUserDetails me = currentUser();
        if (me.getRole() == RoleName.TENANT) {
            Building building = findBuilding(buildingId);
            if (!tenancyRepository.existsByTenantUserIdAndRoomBuildingId(me.getId(), buildingId)) {
                throw new AccessDeniedException("You do not have access to this building");
            }
            return building;
        }
        return requireBuildingAccess(buildingId);
    }

    public void requireRoomView(Room room) {
        CustomUserDetails me = currentUser();
        if (me.getRole() == RoleName.TENANT) {
            if (!tenancyRepository.existsByTenantUserIdAndRoomId(me.getId(), room.getId())) {
                throw new AccessDeniedException("You do not have access to this room");
            }
            return;
        }
        requireBuildingAccess(room.getBuilding().getId());
    }

    private Building findBuilding(Long id) {
        return buildingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
    }
}
