CREATE TABLE artifacts (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    worktree_id UUID REFERENCES execution_worktrees(id),
    artifact_type VARCHAR(64) NOT NULL,
    relative_path VARCHAR(2048) NOT NULL,
    sha256 VARCHAR(64) NOT NULL,
    operation VARCHAR(16) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_artifacts_workflow ON artifacts(workflow_id);
