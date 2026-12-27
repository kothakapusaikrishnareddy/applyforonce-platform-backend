package com.applyforonce.tracker.repository;

import java.util.UUID;

import com.applyforonce.tracker.entity.JobMatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobMatchRepository extends JpaRepository<JobMatch, UUID> {
}
