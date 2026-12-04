CREATE TABLE security_findings (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    worktree_id UUID NOT NULL REFERENCES execution_worktrees(id),
    severity VARCHAR(16) NOT NULL,
    rule_id VARCHAR(64) NOT NULL,
    relative_path VARCHAR(2048),
    description VARCHAR(2000) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE review_reports (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    worktree_id UUID NOT NULL REFERENCES execution_worktrees(id),
    recommendation VARCHAR(32) NOT NULL,
    summary TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_security_findings_workflow ON security_findings(workflow_id);
CREATE INDEX idx_review_reports_workflow ON review_reports(workflow_id);
