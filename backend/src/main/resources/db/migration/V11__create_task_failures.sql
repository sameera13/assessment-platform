CREATE TABLE task_failures (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    task_id UUID NOT NULL REFERENCES engineering_tasks(id),
    failure_class VARCHAR(32) NOT NULL,
    details VARCHAR(4000),
    status VARCHAR(32) NOT NULL,
    retry_count INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    resolved_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_task_failures_workflow ON task_failures(workflow_id);
