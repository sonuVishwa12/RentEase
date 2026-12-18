package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByBuildingId(Long buildingId);
}
