package com.example.rentease_api.repository;

import com.example.rentease_api.entity.BuildingManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BuildingManagerRepository extends JpaRepository<BuildingManager, Long> {

    boolean existsByBuildingIdAndManagerId(Long buildingId, Long managerId);

    Optional<BuildingManager> findByBuildingIdAndManagerId(Long buildingId, Long managerId);

    List<BuildingManager> findByBuildingId(Long buildingId);

    @Query("select bm.building.id from BuildingManager bm where bm.manager.id = :managerId")
    List<Long> findBuildingIdsByManagerId(@Param("managerId") Long managerId);
    void deleteByManagerId(Long managerId);
}
