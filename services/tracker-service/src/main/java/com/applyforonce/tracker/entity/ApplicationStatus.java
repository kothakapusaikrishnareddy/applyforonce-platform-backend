package com.applyforonce.tracker.entity;

import java.util.Set;

/** The stages of a job application, and which stage may follow which. */
public enum ApplicationStatus {

    SAVED, APPLIED, INTERVIEW, OFFER, REJECTED, WITHDRAWN;

    public boolean canMoveTo(ApplicationStatus next) {
        return allowedNext().contains(next);
    }

    private Set<ApplicationStatus> allowedNext() {
        return switch (this) {
            case SAVED -> Set.of(APPLIED, WITHDRAWN);
            case APPLIED -> Set.of(INTERVIEW, OFFER, REJECTED, WITHDRAWN);
            case INTERVIEW -> Set.of(OFFER, REJECTED, WITHDRAWN);
            // An offer can still be cancelled by the company or declined by the candidate.
            case OFFER -> Set.of(REJECTED, WITHDRAWN);
            case REJECTED, WITHDRAWN -> Set.of();
        };
    }
}
