CREATE TABLE requirements (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    original_text TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_requirements_project_id ON requirements(project_id);

CREATE TABLE requirement_versions (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    version_number INTEGER NOT NULL,
    input_text TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_requirement_version UNIQUE (requirement_id, version_number),
    CONSTRAINT chk_requirement_version_positive CHECK (version_number > 0)
);
