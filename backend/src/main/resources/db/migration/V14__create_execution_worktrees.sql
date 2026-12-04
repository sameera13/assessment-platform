CREATE TABLE execution_worktrees (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    project_id UUID NOT NULL REFERENCES projects(id),
    branch_name VARCHAR(255) NOT NULL,
    worktree_location VARCHAR(2048) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_execution_worktrees_workflow ON execution_worktrees(workflow_id);
