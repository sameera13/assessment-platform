CREATE TABLE workflows (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    status VARCHAR(32) NOT NULL,
    current_stage VARCHAR(64) NOT NULL,
    retry_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE workflow_events (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    event_type VARCHAR(64) NOT NULL,
    actor VARCHAR(64) NOT NULL,
    details TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_workflows_requirement ON workflows(requirement_id);
CREATE INDEX idx_workflow_events_workflow ON workflow_events(workflow_id);
