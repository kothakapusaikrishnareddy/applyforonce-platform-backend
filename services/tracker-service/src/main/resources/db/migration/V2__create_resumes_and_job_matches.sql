CREATE TABLE resumes (
    user_id    UUID PRIMARY KEY,
    content    TEXT        NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

-- The latest AI match for an application. Saved because each match costs money to create.
CREATE TABLE job_matches (
    application_id UUID PRIMARY KEY REFERENCES job_applications (id) ON DELETE CASCADE,
    score          INTEGER     NOT NULL CHECK (score BETWEEN 0 AND 100),
    summary        TEXT        NOT NULL,
    matched_skills TEXT[]      NOT NULL,
    missing_skills TEXT[]      NOT NULL,
    suggestions    TEXT[]      NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL
);
