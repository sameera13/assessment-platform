package com.example.engineeringplatform.replanning;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "replans")
public class Replan {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "from_requirement_version_id", nullable = false, updatable = false)
	private UUID fromVersionId;

	@Column(name = "to_requirement_version_id", nullable = false, updatable = false)
	private UUID toVersionId;

	@Column(nullable = false, length = 2000)
	private String reason;

	@Column(name = "stale_task_ids", columnDefinition = "text")
	private String staleTaskIds;

	@Column(name = "preserved_task_ids", columnDefinition = "text")
	private String preservedTaskIds;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected Replan() {
	}

	public Replan(UUID workflowId, UUID fromVersionId, UUID toVersionId, String reason,
			String staleTaskIds, String preservedTaskIds) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.fromVersionId = fromVersionId;
		this.toVersionId = toVersionId;
		this.reason = reason;
		this.staleTaskIds = staleTaskIds;
		this.preservedTaskIds = preservedTaskIds;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getFromVersionId() { return fromVersionId; }
	public UUID getToVersionId() { return toVersionId; }
	public String getReason() { return reason; }
	public String getStaleTaskIds() { return staleTaskIds; }
	public String getPreservedTaskIds() { return preservedTaskIds; }
	public Instant getCreatedAt() { return createdAt; }
}
