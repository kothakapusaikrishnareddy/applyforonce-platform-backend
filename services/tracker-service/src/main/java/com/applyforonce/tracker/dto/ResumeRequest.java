package com.applyforonce.tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResumeRequest(
    @NotBlank(message = "Resume text is required") @Size(max = 20_000) String content
) {}
