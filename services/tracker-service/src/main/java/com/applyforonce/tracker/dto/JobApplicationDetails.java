package com.applyforonce.tracker.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.applyforonce.tracker.entity.ApplicationStatus;
import com.applyforonce.tracker.entity.JobApplication;

public record JobApplicationDetails(
    UUID id,
    String company,
    String jobTitle,
    String jobUrl,
    String jobDescription,
    String notes,
    ApplicationStatus status,
    Instant createdAt,
    Instant updatedAt,
    List<HistoryEntry> history
) {
    public record HistoryEntry(ApplicationStatus status, Instant changedAt) {}

    public static JobApplicationDetails from(JobApplication a) {
        return new JobApplicationDetails(
            a.getId(), a.getCompany(), a.getJobTitle(), a.getJobUrl(), a.getJobDescription(),
            a.getNotes(), a.getStatus(), a.getCreatedAt(), a.getUpdatedAt(),
            a.getHistory().stream()
                .map(change -> new HistoryEntry(change.getStatus(), change.getChangedAt()))
                .toList());
    }
}
