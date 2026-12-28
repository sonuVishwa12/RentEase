package com.example.rentease_api.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record MoveOutRequest(@NotNull LocalDate moveOutDate) {}
