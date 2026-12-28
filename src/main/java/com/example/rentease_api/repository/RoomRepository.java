package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Room;
import com.example.rentease_api.enums.RoomStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    boolean existsByBuildingId(Long buildingId);

    boolean existsByBuildingIdAndRoomNumber(Long buildingId, String roomNumber);

    Page<Room> findByBuildingId(Long buildingId, Pageable pageable);

    Page<Room> findByBuildingIdAndStatus(Long buildingId, RoomStatus status, Pageable pageable);

    @Query(value = "SELECT * FROM rooms WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    long countByBuildingIdIn(Collection<Long> ids);

    long countByBuildingIdInAndStatus(Collection<Long> ids, RoomStatus status);

    long countByBuildingIdInAndCreatedAtBefore(Collection<Long> ids, LocalDateTime before);

    @Query("""
            select r.building.id, count(r), sum(case when r.status = :occupied then 1 else 0 end)
            from Room r
            where r.building.id in :ids
            group by r.building.id
            """)
    List<Object[]> roomStatsByBuilding(@Param("ids") Collection<Long> ids, @Param("occupied") RoomStatus occupied);
}
