CREATE TABLE approvals (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    action VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    requester VARCHAR(200),
    approver VARCHAR(200),
    comments VARCHAR(2000),
    evidence_refs TEXT,
    requested_at TIMESTAMP WITH TIME ZONE NOT NULL,
    decided_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_approvals_workflow ON approvals(workflow_id);
