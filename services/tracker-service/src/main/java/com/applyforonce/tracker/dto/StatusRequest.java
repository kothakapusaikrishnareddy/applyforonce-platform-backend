package com.applyforonce.tracker.dto;

import com.applyforonce.tracker.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(
    @NotNull(message = "Status is required") ApplicationStatus status
) {}
