package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.enums.TenancyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TenancyRepository extends JpaRepository<Tenancy, Long> {

    boolean existsByRoomId(Long roomId);

    Optional<Tenancy> findByTenantIdAndStatus(Long tenantId, TenancyStatus status);

    Optional<Tenancy> findFirstByTenantIdOrderByIdDesc(Long tenantId);

    List<Tenancy> findByTenantId(Long tenantId);

    Page<Tenancy> findByRoomBuildingIdInAndStatus(Collection<Long> buildingIds, TenancyStatus status, Pageable pageable);

    @Query("select t.room.building.id from Tenancy t where t.tenant.id = :tenantId")
    List<Long> findBuildingIdsByTenantId(@Param("tenantId") Long tenantId);

    boolean existsByTenantUserIdAndRoomId(Long userId, Long roomId);

    boolean existsByTenantUserIdAndRoomBuildingId(Long userId, Long buildingId);
}
