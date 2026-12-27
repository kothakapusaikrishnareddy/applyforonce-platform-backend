package com.applyforonce.tracker.service;

import java.time.Instant;
import java.util.UUID;

import com.applyforonce.tracker.ai.JobMatcher;
import com.applyforonce.tracker.ai.MatchResult;
import com.applyforonce.tracker.dto.JobApplicationDetails;
import com.applyforonce.tracker.dto.JobMatchResponse;
import com.applyforonce.tracker.dto.ResumeResponse;
import com.applyforonce.tracker.entity.JobMatch;
import com.applyforonce.tracker.entity.Resume;
import com.applyforonce.tracker.exception.MissingInputException;
import com.applyforonce.tracker.repository.JobMatchRepository;
import com.applyforonce.tracker.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Not @Transactional on purpose. The AI call can take many seconds, and a transaction would hold
 * a database connection all that time. Each repository call below is its own short transaction.
 */
@Service
@RequiredArgsConstructor
public class JobMatchService {

    private final JobApplicationService applications;
    private final ResumeRepository resumes;
    private final JobMatchRepository matches;
    private final JobMatcher jobMatcher;

    public ResumeResponse saveResume(UUID userId, String content) {
        return ResumeResponse.from(resumes.save(new Resume(userId, content, Instant.now())));
    }

    public ResumeResponse getResume(UUID userId) {
        return resumes.findById(userId)
            .map(ResumeResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No resume saved yet"));
    }

    public JobMatchResponse createMatch(UUID userId, UUID applicationId) {
        JobApplicationDetails application = applications.get(userId, applicationId);
        Resume resume = resumes.findById(userId)
            .orElseThrow(() -> new MissingInputException("Save your resume first"));
        if (application.jobDescription() == null || application.jobDescription().isBlank()) {
            throw new MissingInputException("Add the job description first");
        }

        MatchResult result = jobMatcher.match(
            resume.getContent(), application.jobTitle(), application.jobDescription());

        return JobMatchResponse.from(matches.save(new JobMatch(applicationId, result, Instant.now())));
    }

    public JobMatchResponse getMatch(UUID userId, UUID applicationId) {
        applications.get(userId, applicationId); // checks that the application is this user's
        return matches.findById(applicationId)
            .map(JobMatchResponse::from)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "This application has not been matched yet"));
    }
}
