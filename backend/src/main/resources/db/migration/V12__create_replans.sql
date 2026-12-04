CREATE TABLE replans (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    from_requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    to_requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    reason VARCHAR(2000) NOT NULL,
    stale_task_ids TEXT,
    preserved_task_ids TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_replans_workflow ON replans(workflow_id);
