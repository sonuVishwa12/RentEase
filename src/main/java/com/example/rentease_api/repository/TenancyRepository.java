package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Tenancy;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenancyRepository extends JpaRepository<Tenancy, Long> {
    boolean existsByRoomId(Long roomId);
}
