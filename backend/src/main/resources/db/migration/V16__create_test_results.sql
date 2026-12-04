CREATE TABLE test_results (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    worktree_id UUID NOT NULL REFERENCES execution_worktrees(id),
    command_text VARCHAR(2000) NOT NULL,
    status VARCHAR(32) NOT NULL,
    exit_code INTEGER,
    output_summary TEXT,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_test_results_workflow ON test_results(workflow_id);
