package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.PayRentRequest;
import com.example.rentease_api.dto.request.PaymentRequest;
import com.example.rentease_api.dto.request.PaymentUpdateRequest;
import com.example.rentease_api.entity.Building;
import com.example.rentease_api.entity.Payment;
import com.example.rentease_api.entity.Role;
import com.example.rentease_api.entity.Room;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.entity.Tenant;
import com.example.rentease_api.entity.User;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import com.example.rentease_api.enums.RoleName;
import com.example.rentease_api.enums.UserStatus;
import com.example.rentease_api.exception.AccessDeniedException;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.repository.PaymentRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.security.CustomUserDetails;
import com.example.rentease_api.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock PaymentRepository paymentRepository;
    @Mock TenancyRepository tenancyRepository;
    @Mock UserRepository userRepository;
    @Mock AccessService accessService;

    @InjectMocks PaymentServiceImpl service;

    @Test
    void add_depositWithBillingMonth_throwsBadRequest() {
        when(tenancyRepository.findFirstByTenantIdOrderByIdDesc(1L))
                .thenReturn(Optional.of(Tenancy.builder().build()));

        PaymentRequest request = new PaymentRequest(PaymentType.DEPOSIT, new BigDecimal("30000"), "2026-12",
                LocalDate.of(2026, 12, 1), null, null, null, null);

        assertThrows(BadRequestException.class, () -> service.add(1L, request));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void add_rentWithoutBillingMonth_throwsBadRequest() {
        when(tenancyRepository.findFirstByTenantIdOrderByIdDesc(1L))
                .thenReturn(Optional.of(Tenancy.builder().build()));

        PaymentRequest request = new PaymentRequest(PaymentType.MONTHLY_RENT, new BigDecimal("15000"), null,
                LocalDate.of(2026, 12, 10), null, null, null, null);

        assertThrows(BadRequestException.class, () -> service.add(1L, request));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void add_statusPaidWithoutPaymentDate_throwsBadRequest() {
        when(tenancyRepository.findFirstByTenantIdOrderByIdDesc(1L))
                .thenReturn(Optional.of(Tenancy.builder().build()));

        PaymentRequest request = new PaymentRequest(PaymentType.MONTHLY_RENT, new BigDecimal("15000"), "2026-12",
                LocalDate.of(2026, 12, 10), PaymentStatus.PAID, null, null, null);

        assertThrows(BadRequestException.class, () -> service.add(1L, request));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void add_duplicateRentSameMonth_throwsConflict() {
        Tenancy tenancy = Tenancy.builder().build();
        ReflectionTestUtils.setField(tenancy, "id", 10L);
        when(tenancyRepository.findFirstByTenantIdOrderByIdDesc(1L)).thenReturn(Optional.of(tenancy));
        when(paymentRepository.existsByTenancyIdAndPaymentTypeAndBillingMonth(10L, PaymentType.MONTHLY_RENT, "2026-12"))
                .thenReturn(true);

        PaymentRequest request = new PaymentRequest(PaymentType.MONTHLY_RENT, new BigDecimal("15000"), "2026-12",
                LocalDate.of(2026, 12, 10), null, null, null, null);

        assertThrows(ConflictException.class, () -> service.add(1L, request));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void update_changeAmountOfPaidPayment_throwsConflict() {
        Room room = Room.builder().building(Building.builder().build()).build();
        Tenancy tenancy = Tenancy.builder().room(room).build();
        Payment payment = Payment.builder()
                .tenancy(tenancy)
                .amount(new BigDecimal("15000"))
                .status(PaymentStatus.PAID)
                .paymentDate(LocalDate.of(2026, 12, 5))
                .build();
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        PaymentUpdateRequest request = new PaymentUpdateRequest(new BigDecimal("99"), null, null, null, null, null);

        assertThrows(ConflictException.class, () -> service.update(1L, request));
    }

    @Test
    void payRent_someoneElsesRent_throwsAccessDenied() {
        CustomUserDetails me = tenantDetails(100L);
        Payment payment = paymentForUser(200L, PaymentType.MONTHLY_RENT, PaymentStatus.PENDING);
        when(accessService.currentUser()).thenReturn(me);
        when(paymentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> service.payRent(1L, new PayRentRequest("UPI-123")));
    }

    @Test
    void payRent_electricityBill_throwsAccessDenied() {
        CustomUserDetails me = tenantDetails(100L);
        Payment payment = paymentForUser(100L, PaymentType.ELECTRICITY_BILL, PaymentStatus.PENDING);
        when(accessService.currentUser()).thenReturn(me);
        when(paymentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(payment));

        assertThrows(AccessDeniedException.class, () -> service.payRent(1L, new PayRentRequest("UPI-123")));
    }

    @Test
    void payRent_alreadyPaid_throwsConflict() {
        CustomUserDetails me = tenantDetails(100L);
        Payment payment = paymentForUser(100L, PaymentType.MONTHLY_RENT, PaymentStatus.PAID);
        when(accessService.currentUser()).thenReturn(me);
        when(paymentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(payment));

        assertThrows(ConflictException.class, () -> service.payRent(1L, new PayRentRequest("UPI-123")));
    }

    private CustomUserDetails tenantDetails(Long userId) {
        Role role = Role.builder().name(RoleName.TENANT).build();
        User user = User.builder()
                .email("t" + userId + "@example.com")
                .passwordHash("hash")
                .role(role)
                .status(UserStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(user, "id", userId);
        return new CustomUserDetails(user);
    }

    private Payment paymentForUser(Long userId, PaymentType type, PaymentStatus status) {
        User user = User.builder().build();
        ReflectionTestUtils.setField(user, "id", userId);
        Tenant tenant = Tenant.builder().user(user).build();
        Tenancy tenancy = Tenancy.builder().tenant(tenant).build();
        return Payment.builder().tenancy(tenancy).paymentType(type).status(status).build();
    }
}
