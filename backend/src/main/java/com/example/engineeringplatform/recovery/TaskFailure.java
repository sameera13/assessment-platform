package com.example.engineeringplatform.recovery;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "task_failures")
public class TaskFailure {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "task_id", nullable = false, updatable = false)
	private UUID taskId;

	@Column(name = "failure_class", nullable = false, length = 32)
	private String failureClass;

	@Column(length = 4000)
	private String details;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "retry_count", nullable = false)
	private int retryCount;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	protected TaskFailure() {
	}

	public TaskFailure(UUID workflowId, UUID taskId, String failureClass, String details,
			String status, int retryCount) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.taskId = taskId;
		this.failureClass = failureClass;
		this.details = details;
		this.status = status;
		this.retryCount = retryCount;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getTaskId() { return taskId; }
	public String getFailureClass() { return failureClass; }
	public String getDetails() { return details; }
	public String getStatus() { return status; }
	public int getRetryCount() { return retryCount; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getResolvedAt() { return resolvedAt; }

	public void resolve(String status) {
		this.status = status;
		this.resolvedAt = Instant.now();
	}
}
