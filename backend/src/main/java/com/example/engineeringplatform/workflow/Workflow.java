package com.example.engineeringplatform.workflow;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflows")
public class Workflow {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "requirement_version_id", nullable = false, updatable = false)
	private UUID requirementVersionId;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "current_stage", nullable = false, length = 64)
	private String currentStage;

	@Column(name = "retry_count", nullable = false)
	private int retryCount;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Workflow() {
	}

	public Workflow(UUID requirementId, UUID requirementVersionId) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.requirementVersionId = requirementVersionId;
		this.status = "RUNNING";
		this.currentStage = "TASK_PLANNING";
		this.retryCount = 0;
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	public UUID getId() { return id; }
	public UUID getRequirementId() { return requirementId; }
	public UUID getRequirementVersionId() { return requirementVersionId; }
	public String getStatus() { return status; }
	public String getCurrentStage() { return currentStage; }
	public int getRetryCount() { return retryCount; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void setStatus(String status) {
		this.status = status;
		this.updatedAt = Instant.now();
	}

	public void setCurrentStage(String currentStage) {
		this.currentStage = currentStage;
		this.updatedAt = Instant.now();
	}

	public void incrementRetry() {
		this.retryCount++;
		this.updatedAt = Instant.now();
	}
}
