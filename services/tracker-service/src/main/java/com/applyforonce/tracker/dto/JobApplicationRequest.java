package com.applyforonce.tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record JobApplicationRequest(
    @NotBlank(message = "Company is required") @Size(max = 150) String company,
    @NotBlank(message = "Job title is required") @Size(max = 150) String jobTitle,
    @URL(regexp = "^https?://.*", message = "Enter a valid http or https link") @Size(max = 2000) String jobUrl,
    @Size(max = 20_000) String jobDescription,
    @Size(max = 5_000) String notes
) {}
