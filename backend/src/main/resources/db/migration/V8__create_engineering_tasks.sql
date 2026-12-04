CREATE TABLE engineering_tasks (
    id UUID PRIMARY KEY,
    requirement_id UUID NOT NULL REFERENCES requirements(id),
    requirement_version_id UUID NOT NULL REFERENCES requirement_versions(id),
    task_key VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    assigned_agent VARCHAR(64) NOT NULL,
    priority VARCHAR(16) NOT NULL,
    expected_output VARCHAR(2000) NOT NULL,
    acceptance_criteria TEXT NOT NULL,
    status VARCHAR(32) NOT NULL,
    retry_count INTEGER NOT NULL,
    approval_required BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_task_requirement_key UNIQUE (requirement_id, task_key)
);

CREATE TABLE task_dependencies (
    task_id UUID NOT NULL REFERENCES engineering_tasks(id),
    depends_on_task_id UUID NOT NULL REFERENCES engineering_tasks(id),
    PRIMARY KEY (task_id, depends_on_task_id),
    CONSTRAINT chk_no_self_dependency CHECK (task_id <> depends_on_task_id)
);

CREATE INDEX idx_engineering_tasks_requirement
    ON engineering_tasks(requirement_id);
