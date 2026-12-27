package com.applyforonce.tracker.controller;

import java.util.UUID;

import com.applyforonce.tracker.dto.JobMatchResponse;
import com.applyforonce.tracker.dto.ResumeRequest;
import com.applyforonce.tracker.dto.ResumeResponse;
import com.applyforonce.tracker.service.JobMatchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class JobMatchController {

    private final JobMatchService service;

    @PutMapping("/resume")
    public ResumeResponse saveResume(@AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ResumeRequest request) {

        return service.saveResume(userId(jwt), request.content());
    }

    @GetMapping("/resume")
    public ResumeResponse getResume(@AuthenticationPrincipal Jwt jwt) {
        return service.getResume(userId(jwt));
    }

    /** Runs a new match and replaces the saved one. */
    @PostMapping("/applications/{id}/match")
    public JobMatchResponse createMatch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.createMatch(userId(jwt), id);
    }

    @GetMapping("/applications/{id}/match")
    public JobMatchResponse getMatch(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.getMatch(userId(jwt), id);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
