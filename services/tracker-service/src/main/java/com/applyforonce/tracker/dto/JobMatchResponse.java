package com.applyforonce.tracker.dto;

import java.time.Instant;
import java.util.List;

import com.applyforonce.tracker.entity.JobMatch;

public record JobMatchResponse(
    int score,
    String summary,
    List<String> matchedSkills,
    List<String> missingSkills,
    List<String> suggestions,
    Instant createdAt
) {
    public static JobMatchResponse from(JobMatch m) {
        return new JobMatchResponse(m.getScore(), m.getSummary(), m.getMatchedSkills(),
            m.getMissingSkills(), m.getSuggestions(), m.getCreatedAt());
    }
}
