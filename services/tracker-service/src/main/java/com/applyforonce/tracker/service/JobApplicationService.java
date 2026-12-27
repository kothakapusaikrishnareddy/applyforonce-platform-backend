package com.applyforonce.tracker.service;

import java.time.Instant;
import java.util.UUID;

import com.applyforonce.tracker.dto.JobApplicationDetails;
import com.applyforonce.tracker.dto.JobApplicationRequest;
import com.applyforonce.tracker.dto.JobApplicationSummary;
import com.applyforonce.tracker.entity.ApplicationStatus;
import com.applyforonce.tracker.entity.JobApplication;
import com.applyforonce.tracker.exception.ApplicationNotFoundException;
import com.applyforonce.tracker.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class JobApplicationService {

    private final JobApplicationRepository applications;

    public JobApplicationDetails create(UUID userId, JobApplicationRequest request) {
        Instant now = Instant.now();
        JobApplication application = new JobApplication(userId, now);
        applyDetails(application, request, now);
        return JobApplicationDetails.from(applications.save(application));
    }

    @Transactional(readOnly = true)
    public Page<JobApplicationSummary> list(UUID userId, ApplicationStatus status, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size);
        Page<JobApplication> found = status == null
            ? applications.findByUserIdOrderByUpdatedAtDesc(userId, pageRequest)
            : applications.findByUserIdAndStatusOrderByUpdatedAtDesc(userId, status, pageRequest);
        return found.map(JobApplicationSummary::from);
    }

    @Transactional(readOnly = true)
    public JobApplicationDetails get(UUID userId, UUID id) {
        return JobApplicationDetails.from(find(userId, id));
    }

    // No save() below: Hibernate notices the changes and writes them when the transaction commits.

    public JobApplicationDetails update(UUID userId, UUID id, JobApplicationRequest request) {
        JobApplication application = find(userId, id);
        applyDetails(application, request, Instant.now());
        return JobApplicationDetails.from(application);
    }

    public JobApplicationDetails changeStatus(UUID userId, UUID id, ApplicationStatus next) {
        JobApplication application = find(userId, id);
        application.moveTo(next, Instant.now());
        return JobApplicationDetails.from(application);
    }

    public void delete(UUID userId, UUID id) {
        applications.delete(find(userId, id));
    }

    private JobApplication find(UUID userId, UUID id) {
        return applications.findByIdAndUserId(id, userId)
            .orElseThrow(ApplicationNotFoundException::new);
    }

    private static void applyDetails(JobApplication application, JobApplicationRequest request, Instant now) {
        application.updateDetails(request.company().trim(), request.jobTitle().trim(),
            request.jobUrl(), request.jobDescription(), request.notes(), now);
    }
}
