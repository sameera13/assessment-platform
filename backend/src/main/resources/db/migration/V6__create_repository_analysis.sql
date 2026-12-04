CREATE TABLE repository_analysis (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    repository_location VARCHAR(2048) NOT NULL,
    status VARCHAR(32) NOT NULL,
    summary_json TEXT NOT NULL,
    files_scanned INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_repository_analysis_project_id ON repository_analysis(project_id);
