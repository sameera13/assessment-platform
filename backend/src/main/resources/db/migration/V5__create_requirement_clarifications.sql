CREATE TABLE requirement_clarifications (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    from_version_number INTEGER NOT NULL,
    to_version_number INTEGER NOT NULL,
    answers_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_requirement_clarifications_requirement
    ON requirement_clarifications(requirement_id);
