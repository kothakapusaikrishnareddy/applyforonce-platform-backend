package com.applyforonce.tracker.repository;

import java.util.UUID;

import com.applyforonce.tracker.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, UUID> {
}
