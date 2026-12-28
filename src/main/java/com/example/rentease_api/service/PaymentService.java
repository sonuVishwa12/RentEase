package com.example.rentease_api.service;

import com.example.rentease_api.dto.request.PayRentRequest;
import com.example.rentease_api.dto.request.PaymentRequest;
import com.example.rentease_api.dto.request.PaymentUpdateRequest;
import com.example.rentease_api.dto.response.PageResponse;
import com.example.rentease_api.dto.response.PaymentReportResponse;
import com.example.rentease_api.dto.response.PaymentResponse;
import com.example.rentease_api.enums.PaymentStatus;
import com.example.rentease_api.enums.PaymentType;
import org.springframework.data.domain.Pageable;

public interface PaymentService {
    PaymentResponse add(Long tenantId, PaymentRequest request);
    PageResponse<PaymentResponse> listForTenant(Long tenantId, PaymentType type, PaymentStatus status,
                                                String month, Pageable pageable);
    PaymentResponse update(Long id, PaymentUpdateRequest request);
    void delete(Long id);
    PaymentReportResponse report(String month, Long buildingId, PaymentType type, PaymentStatus status, Pageable pageable);
    PaymentResponse payRent(Long paymentId, PayRentRequest request);
}
