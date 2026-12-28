package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Role;
import com.example.rentease_api.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
