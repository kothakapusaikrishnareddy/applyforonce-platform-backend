package com.applyforonce.tracker.dto;

import java.time.Instant;

import com.applyforonce.tracker.entity.Resume;

public record ResumeResponse(String content, Instant updatedAt) {

    public static ResumeResponse from(Resume resume) {
        return new ResumeResponse(resume.getContent(), resume.getUpdatedAt());
    }
}
