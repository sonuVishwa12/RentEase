package com.example.rentease_api.service.impl;

import com.example.rentease_api.dto.request.PayRentRequest;
import com.example.rentease_api.dto.request.PaymentRequest;
import com.example.rentease_api.dto.request.PaymentUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.PaymentReportResponse;
import com.example.rentease_api.dto.response.PaymentResponse;
import com.example.rentease_api.entity.Payment;
import com.example.rentease_api.entity.Tenancy;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import com.example.rentease_api.exception.AccessDeniedException;
import com.example.rentease_api.exception.BadRequestException;
import com.example.rentease_api.exception.ConflictException;
import com.example.rentease_api.exception.ResourceNotFoundException;
import com.example.rentease_api.repository.PaymentRepository;
import com.example.rentease_api.repository.TenancyRepository;
import com.example.rentease_api.repository.UserRepository;
import com.example.rentease_api.security.AccessService;
import com.example.rentease_api.security.CustomUserDetails;
import com.example.rentease_api.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final TenancyRepository tenancyRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @Override
    @Transactional
    public PaymentResponse add(Long tenantId, PaymentRequest request) {
        accessService.requireTenantAccess(tenantId);
        Tenancy tenancy = tenancyRepository.findFirstByTenantIdOrderByIdDesc(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenancy not found"));

        boolean deposit = request.paymentType() == PaymentType.DEPOSIT;
        if (deposit && request.billingMonth() != null) {
            throw new BadRequestException("Billing month must not be given for a deposit");
        }
        if (!deposit && request.billingMonth() == null) {
            throw new BadRequestException("Billing month is required for " + request.paymentType());
        }

        PaymentStatus status = request.status() == null ? PaymentStatus.PENDING : request.status();
        if (status == PaymentStatus.PAID && request.paymentDate() == null) {
            throw new BadRequestException("Payment date is required when the status is PAID");
        }
        if (status == PaymentStatus.PENDING && request.paymentDate() != null) {
            throw new BadRequestException("Payment date must be empty while the payment is PENDING");
        }

        boolean duplicate = deposit
                ? paymentRepository.existsByTenancyIdAndPaymentType(tenancy.getId(), PaymentType.DEPOSIT)
                : paymentRepository.existsByTenancyIdAndPaymentTypeAndBillingMonth(
                        tenancy.getId(), request.paymentType(), request.billingMonth());
        if (duplicate) {
            throw new ConflictException(deposit
                    ? "A deposit is already recorded for this tenancy"
                    : request.paymentType() + " for " + request.billingMonth() + " already exists");
        }

        Payment payment = Payment.builder()
                .tenancy(tenancy)
                .paymentType(request.paymentType())
                .amount(request.amount())
                .billingMonth(request.billingMonth())
                .dueDate(request.dueDate())
                .status(status)
                .paymentDate(request.paymentDate())
                .referenceNumber(request.referenceNumber())
                .notes(request.notes())
                .recordedBy(userRepository.getReferenceById(accessService.currentUserId()))
                .build();

        return PaymentResponse.from(paymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> listForTenant(Long tenantId, PaymentType type, PaymentStatus status,
                                                       String month, Pageable pageable) {
        accessService.requireTenantView(tenantId);
        if (month != null) {
            validateMonth(month);
        }
        return PageResponse.of(paymentRepository.search(tenantId, type, status, month, pageable)
                .map(PaymentResponse::from));
    }

    @Override
    @Transactional
    public PaymentResponse update(Long id, PaymentUpdateRequest request) {
        Payment payment = findPayment(id);
        accessService.requireBuildingAccess(buildingIdOf(payment));

        if (payment.getStatus() == PaymentStatus.PAID) {
            if (request.amount() != null && request.amount().compareTo(payment.getAmount()) != 0) {
                throw new ConflictException("The amount of a paid payment cannot be changed");
            }
            if (request.status() == PaymentStatus.PENDING) {
                throw new ConflictException("A paid payment cannot be set back to pending");
            }
        }

        PaymentStatus target = request.status() != null ? request.status() : payment.getStatus();
        if (target == PaymentStatus.PENDING && request.paymentDate() != null) {
            throw new BadRequestException("Payment date must be empty while the payment is PENDING");
        }
        if (target == PaymentStatus.PAID) {
            LocalDate date = request.paymentDate() != null ? request.paymentDate() : payment.getPaymentDate();
            if (date == null) {
                throw new BadRequestException("Payment date is required to mark a payment as PAID");
            }
            payment.setPaymentDate(date);
            payment.setStatus(PaymentStatus.PAID);
        }

        if (request.amount() != null) payment.setAmount(request.amount());
        if (request.dueDate() != null) payment.setDueDate(request.dueDate());
        if (request.referenceNumber() != null) payment.setReferenceNumber(request.referenceNumber());
        if (request.notes() != null) payment.setNotes(request.notes());

        return PaymentResponse.from(payment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Payment payment = findPayment(id);
        accessService.requireBuildingAccess(buildingIdOf(payment));
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ConflictException("A paid payment cannot be deleted");
        }
        paymentRepository.delete(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentReportResponse report(String month, Long buildingId, PaymentType type,
                                        PaymentStatus status, Pageable pageable) {
        validateMonth(month);

        List<Long> buildingIds;
        if (buildingId != null) {
            accessService.requireBuildingAccess(buildingId);
            buildingIds = List.of(buildingId);
        } else {
            buildingIds = accessService.accessibleBuildingIds();
        }
        if (buildingIds.isEmpty()) {
            return new PaymentReportResponse(new PaymentReportResponse.Summary(BigDecimal.ZERO, BigDecimal.ZERO, 0),
                    List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0);
        }

        Page<Payment> page = paymentRepository.findReport(month, buildingIds, type, status, pageable);
        BigDecimal paid = paymentRepository.sumReport(month, buildingIds, type, PaymentStatus.PAID);
        BigDecimal pending = paymentRepository.sumReport(month, buildingIds, type, PaymentStatus.PENDING);

        return new PaymentReportResponse(
                new PaymentReportResponse.Summary(paid, pending, page.getTotalElements()),
                page.getContent().stream().map(PaymentReportResponse.Item::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    @Transactional
    public PaymentResponse payRent(Long paymentId, PayRentRequest request) {
        CustomUserDetails me = accessService.currentUser();

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        Long ownerUserId = payment.getTenancy().getTenant().getUser().getId();
        if (!ownerUserId.equals(me.getId())) {
            throw new AccessDeniedException("You can only pay your own rent");
        }
        if (payment.getPaymentType() != PaymentType.MONTHLY_RENT
                && payment.getPaymentType() != PaymentType.WATER_BILL
                && payment.getPaymentType() != PaymentType.ELECTRICITY_BILL) {
            throw new AccessDeniedException("Tenants can only pay monthly rent, water bill, or electricity bill");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ConflictException("This payment is already paid");
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setPaymentDate(LocalDate.now());
        payment.setReferenceNumber(request.referenceNumber().trim());
        payment.setRecordedBy(userRepository.getReferenceById(me.getId()));

        return PaymentResponse.from(payment);
    }

    private void validateMonth(String month) {
        try {
            YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Month must be in yyyy-MM format");
        }
    }

    private Payment findPayment(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
    }

    private Long buildingIdOf(Payment payment) {
        return payment.getTenancy().getRoom().getBuilding().getId();
    }
}
