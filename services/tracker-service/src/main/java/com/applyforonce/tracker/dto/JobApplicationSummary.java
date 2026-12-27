package com.applyforonce.tracker.dto;

import java.time.Instant;
import java.util.UUID;

import com.applyforonce.tracker.entity.ApplicationStatus;
import com.applyforonce.tracker.entity.JobApplication;

/** One row in the list, without the long texts and the history. */
public record JobApplicationSummary(
    UUID id,
    String company,
    String jobTitle,
    ApplicationStatus status,
    Instant updatedAt
) {
    public static JobApplicationSummary from(JobApplication a) {
        return new JobApplicationSummary(
            a.getId(), a.getCompany(), a.getJobTitle(), a.getStatus(), a.getUpdatedAt());
    }
}
