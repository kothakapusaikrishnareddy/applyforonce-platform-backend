package com.applyforonce.tracker.ai;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/** The SDK turns this record into a JSON schema, so the reply must have exactly these fields. */
public record MatchResult(
    @JsonPropertyDescription("How well the resume fits the job, from 0 to 100")
    int score,

    @JsonPropertyDescription("Two sentences explaining the score")
    String summary,

    @JsonPropertyDescription("Skills the job asks for that the resume shows")
    List<String> matchedSkills,

    @JsonPropertyDescription("Skills the job asks for that the resume does not show")
    List<String> missingSkills,

    @JsonPropertyDescription("Up to five honest changes to the resume for this job")
    List<String> suggestions
) {}
