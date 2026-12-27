package com.applyforonce.tracker.controller;

import java.util.UUID;

import com.applyforonce.tracker.dto.JobApplicationDetails;
import com.applyforonce.tracker.dto.JobApplicationRequest;
import com.applyforonce.tracker.dto.JobApplicationSummary;
import com.applyforonce.tracker.dto.PageResponse;
import com.applyforonce.tracker.dto.StatusRequest;
import com.applyforonce.tracker.entity.ApplicationStatus;
import com.applyforonce.tracker.service.JobApplicationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
@RequiredArgsConstructor
public class JobApplicationController {

    private final JobApplicationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplicationDetails create(@AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody JobApplicationRequest request) {

        return service.create(userId(jwt), request);
    }

    @GetMapping
    public PageResponse<JobApplicationSummary> list(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required = false) ApplicationStatus status,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {

        return PageResponse.from(service.list(userId(jwt), status, page, size));
    }

    @GetMapping("/{id}")
    public JobApplicationDetails get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.get(userId(jwt), id);
    }

    @PutMapping("/{id}")
    public JobApplicationDetails update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
        @Valid @RequestBody JobApplicationRequest request) {

        return service.update(userId(jwt), id, request);
    }

    @PatchMapping("/{id}/status")
    public JobApplicationDetails changeStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
        @Valid @RequestBody StatusRequest request) {

        return service.changeStatus(userId(jwt), id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(userId(jwt), id);
    }

    /** auth-service stores the user's id as the token's subject. */
    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
