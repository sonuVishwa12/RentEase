package com.example.rentease_api.controller;

import com.example.rentease_api.config.ApiPaths;
import com.example.rentease_api.dto.request.PayRentRequest;
import com.example.rentease_api.dto.request.PaymentRequest;
import com.example.rentease_api.dto.request.PaymentUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.PaymentReportResponse;
import com.example.rentease_api.dto.response.PaymentResponse;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import com.example.rentease_api.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.BASE)
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/tenants/{tenantId}/payments")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<PaymentResponse> add(@PathVariable Long tenantId,
                                               @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.add(tenantId, request));
    }

    @GetMapping("/tenants/{tenantId}/payments")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER','TENANT')")
    public PageResponse<PaymentResponse> listForTenant(@PathVariable Long tenantId,
                                                       @RequestParam(required = false) PaymentType paymentType,
                                                       @RequestParam(required = false) PaymentStatus status,
                                                       @RequestParam(required = false) String month,
                                                       Pageable pageable) {
        return paymentService.listForTenant(tenantId, paymentType, status, month, pageable);
    }

    @PutMapping("/payments/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public PaymentResponse update(@PathVariable Long id, @Valid @RequestBody PaymentUpdateRequest request) {
        return paymentService.update(id, request);
    }

    @DeleteMapping("/payments/{id}")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        paymentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('OWNER','MANAGER')")
    public PaymentReportResponse report(@RequestParam String month,
                                        @RequestParam(required = false) Long buildingId,
                                        @RequestParam(required = false) PaymentType paymentType,
                                        @RequestParam(required = false) PaymentStatus status,
                                        Pageable pageable) {
        return paymentService.report(month, buildingId, paymentType, status, pageable);
    }

    @PostMapping("/payments/{id}/pay")
    @PreAuthorize("hasRole('TENANT')")
    public PaymentResponse pay(@PathVariable Long id, @Valid @RequestBody PayRentRequest request) {
        return paymentService.payRent(id, request);
    }
}
