package com.example.engineeringplatform.execution;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "execution_worktrees")
public class ExecutionWorktree {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "project_id", nullable = false, updatable = false)
	private UUID projectId;

	@Column(name = "branch_name", nullable = false, length = 255)
	private String branchName;

	@Column(name = "worktree_location", nullable = false, length = 2048)
	private String worktreeLocation;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ExecutionWorktree() {
	}

	public ExecutionWorktree(UUID workflowId, UUID projectId, String branchName, String worktreeLocation) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.projectId = projectId;
		this.branchName = branchName;
		this.worktreeLocation = worktreeLocation;
		this.status = "ACTIVE";
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getProjectId() { return projectId; }
	public String getBranchName() { return branchName; }
	public String getWorktreeLocation() { return worktreeLocation; }
	public String getStatus() { return status; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void setStatus(String status) {
		this.status = status;
		this.updatedAt = Instant.now();
	}
}
