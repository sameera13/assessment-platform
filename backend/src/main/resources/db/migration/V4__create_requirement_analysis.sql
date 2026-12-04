CREATE TABLE requirement_analysis (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    title VARCHAR(200) NOT NULL,
    category VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    summary VARCHAR(2000) NOT NULL,
    normalized_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_analysis_version UNIQUE (requirement_version_id)
);
