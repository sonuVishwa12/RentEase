package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Building;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BuildingRepository extends JpaRepository<Building, Long> {

    Page<Building> findByOwnerId(Long ownerId, Pageable pageable);

    @Query("select b.id from Building b where b.owner.id = :ownerId")
    List<Long> findIdsByOwnerId(@Param("ownerId") Long ownerId);

    @Query("select b from Building b where b.id in "
            + "(select bm.building.id from BuildingManager bm where bm.manager.id = :managerId)")
    Page<Building> findAssignedToManager(@Param("managerId") Long managerId, Pageable pageable);

    long countByIdInAndCreatedAtBefore(Collection<Long> ids, LocalDateTime before);
}
