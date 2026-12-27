package com.applyforonce.tracker.ai;

/** Compares a resume with a job. An interface, so tests can replace the paid API with a fake. */
public interface JobMatcher {

    MatchResult match(String resume, String jobTitle, String jobDescription);
}
