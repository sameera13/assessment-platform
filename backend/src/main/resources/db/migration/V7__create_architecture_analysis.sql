CREATE TABLE architecture_analysis (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    project_id UUID NOT NULL REFERENCES projects(id),
    repository_analysis_id UUID NOT NULL REFERENCES repository_analysis(id),
    status VARCHAR(32) NOT NULL,
    summary_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_architecture_requirement_version UNIQUE (requirement_version_id)
);
