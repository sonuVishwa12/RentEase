package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByTenancyTenantId(Long tenantId);
}
