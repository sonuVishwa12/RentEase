package com.example.rentease_api.dto.request;

import jakarta.validation.constraints.NotNull;

public record AssignManagerRequest(@NotNull Long managerId) {}
