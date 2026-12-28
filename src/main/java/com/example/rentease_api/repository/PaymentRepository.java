package com.example.rentease_api.repository;

import com.example.rentease_api.entity.Payment;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByTenancyTenantId(Long tenantId);

    void deleteByTenancyTenantId(Long tenantId);

    boolean existsByTenancyIdAndPaymentType(Long tenancyId, PaymentType paymentType);

    boolean existsByTenancyIdAndPaymentTypeAndBillingMonth(Long tenancyId, PaymentType paymentType, String billingMonth);

    @Query("""
            select p from Payment p
            where p.tenancy.tenant.id = :tenantId
              and (:type is null or p.paymentType = :type)
              and (:status is null or p.status = :status)
              and (:month is null or p.billingMonth = :month)
            order by p.id desc
            """)
    Page<Payment> search(@Param("tenantId") Long tenantId,
                         @Param("type") PaymentType type,
                         @Param("status") PaymentStatus status,
                         @Param("month") String month,
                         Pageable pageable);

    @Query("""
            select p from Payment p
            where p.billingMonth = :month
              and p.tenancy.room.building.id in :buildingIds
              and (:type is null or p.paymentType = :type)
              and (:status is null or p.status = :status)
            order by p.id
            """)
    Page<Payment> findReport(@Param("month") String month,
                             @Param("buildingIds") Collection<Long> buildingIds,
                             @Param("type") PaymentType type,
                             @Param("status") PaymentStatus status,
                             Pageable pageable);

    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.billingMonth = :month
              and p.tenancy.room.building.id in :buildingIds
              and (:type is null or p.paymentType = :type)
              and p.status = :status
            """)
    BigDecimal sumReport(@Param("month") String month,
                         @Param("buildingIds") Collection<Long> buildingIds,
                         @Param("type") PaymentType type,
                         @Param("status") PaymentStatus status);

    @Query(value = "SELECT * FROM payments WHERE id = :id FOR UPDATE", nativeQuery = true)
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select p.status, count(p), coalesce(sum(p.amount), 0)
            from Payment p
            where p.billingMonth = :month and p.tenancy.room.building.id in :ids
            group by p.status
            """)
    List<Object[]> totalsForMonth(@Param("month") String month, @Param("ids") Collection<Long> ids);

    @Query("""
            select p.billingMonth, p.status, coalesce(sum(p.amount), 0)
            from Payment p
            where p.billingMonth between :from and :to and p.tenancy.room.building.id in :ids
            group by p.billingMonth, p.status
            """)
    List<Object[]> monthlyTotals(@Param("from") String from, @Param("to") String to, @Param("ids") Collection<Long> ids);

    @Query("""
            select p.paymentDate, coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = :status and p.paymentDate between :from and :to and p.tenancy.room.building.id in :ids
            group by p.paymentDate
            """)
    List<Object[]> paidPerDay(@Param("status") PaymentStatus status, @Param("from") LocalDate from,
                              @Param("to") LocalDate to, @Param("ids") Collection<Long> ids);

    @Query("""
            select p.dueDate, coalesce(sum(p.amount), 0)
            from Payment p
            where p.status = :status and p.billingMonth = :month and p.tenancy.room.building.id in :ids
            group by p.dueDate
            """)
    List<Object[]> pendingPerDay(@Param("status") PaymentStatus status, @Param("month") String month,
                                 @Param("ids") Collection<Long> ids);
}
