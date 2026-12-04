package com.example.engineeringplatform.planning;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "engineering_tasks")
public class EngineeringTask {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "requirement_version_id", nullable = false, updatable = false)
	private UUID requirementVersionId;

	@Column(name = "task_key", nullable = false, length = 32)
	private String taskKey;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, length = 2000)
	private String description;

	@Column(name = "assigned_agent", nullable = false, length = 64)
	private String assignedAgent;

	@Column(nullable = false, length = 16)
	private String priority;

	@Column(name = "expected_output", nullable = false, length = 2000)
	private String expectedOutput;

	@Column(name = "acceptance_criteria", nullable = false, columnDefinition = "text")
	private String acceptanceCriteria;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "retry_count", nullable = false)
	private int retryCount;

	@Column(name = "approval_required", nullable = false)
	private boolean approvalRequired;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected EngineeringTask() {
	}

	public EngineeringTask(UUID requirementId, UUID requirementVersionId, String taskKey, String title,
			String description, String assignedAgent, String priority, String expectedOutput,
			String acceptanceCriteria, boolean approvalRequired) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.requirementVersionId = requirementVersionId;
		this.taskKey = taskKey;
		this.title = title;
		this.description = description;
		this.assignedAgent = assignedAgent;
		this.priority = priority;
		this.expectedOutput = expectedOutput;
		this.acceptanceCriteria = acceptanceCriteria;
		this.status = "PENDING";
		this.retryCount = 0;
		this.approvalRequired = approvalRequired;
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	public UUID getId() { return id; }
	public UUID getRequirementId() { return requirementId; }
	public UUID getRequirementVersionId() { return requirementVersionId; }
	public String getTaskKey() { return taskKey; }
	public String getTitle() { return title; }
	public String getDescription() { return description; }
	public String getAssignedAgent() { return assignedAgent; }
	public String getPriority() { return priority; }
	public String getExpectedOutput() { return expectedOutput; }
	public String getAcceptanceCriteria() { return acceptanceCriteria; }
	public String getStatus() { return status; }
	public int getRetryCount() { return retryCount; }
	public boolean isApprovalRequired() { return approvalRequired; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public void setStatus(String status) {
		this.status = status;
		this.updatedAt = Instant.now();
	}

	public void incrementRetry() {
		this.retryCount++;
		this.updatedAt = Instant.now();
	}
}
