package com.applyforonce.tracker.entity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.applyforonce.tracker.ai.MatchResult;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "job_matches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class JobMatch {

    @Id
    private UUID applicationId;
    private int score;
    private String summary;

    // PostgreSQL array columns
    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> suggestions;

    private Instant createdAt;

    public JobMatch(UUID applicationId, MatchResult result, Instant createdAt) {
        this.applicationId = applicationId;
        this.score = result.score();
        this.summary = result.summary();
        this.matchedSkills = result.matchedSkills();
        this.missingSkills = result.missingSkills();
        this.suggestions = result.suggestions();
        this.createdAt = createdAt;
    }
}
