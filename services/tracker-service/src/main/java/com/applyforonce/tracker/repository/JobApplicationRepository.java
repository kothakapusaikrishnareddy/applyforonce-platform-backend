package com.applyforonce.tracker.repository;

import java.util.Optional;
import java.util.UUID;

import com.applyforonce.tracker.entity.ApplicationStatus;
import com.applyforonce.tracker.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every query includes the user id, so one user can never load another user's application. */
public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {

    Optional<JobApplication> findByIdAndUserId(UUID id, UUID userId);

    Page<JobApplication> findByUserIdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);

    Page<JobApplication> findByUserIdAndStatusOrderByUpdatedAtDesc(
        UUID userId, ApplicationStatus status, Pageable pageable);
}
