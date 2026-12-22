package com.example.rentease_api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PayRentRequest(@NotBlank @Size(max = 100) String referenceNumber) {}
