package com.example.engineeringplatform.quality;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "review_reports")
public class ReviewReport {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "worktree_id", nullable = false, updatable = false)
	private UUID worktreeId;

	@Column(nullable = false, length = 32)
	private String recommendation;

	@Column(nullable = false, columnDefinition = "text")
	private String summary;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected ReviewReport() {
	}

	public ReviewReport(UUID workflowId, UUID worktreeId, String recommendation, String summary) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.worktreeId = worktreeId;
		this.recommendation = recommendation;
		this.summary = summary;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getWorktreeId() { return worktreeId; }
	public String getRecommendation() { return recommendation; }
	public String getSummary() { return summary; }
	public Instant getCreatedAt() { return createdAt; }
}
