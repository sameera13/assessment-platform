package com.example.engineeringplatform.quality;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "security_findings")
public class SecurityFinding {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "worktree_id", nullable = false, updatable = false)
	private UUID worktreeId;

	@Column(nullable = false, length = 16)
	private String severity;

	@Column(name = "rule_id", nullable = false, length = 64)
	private String ruleId;

	@Column(name = "relative_path", length = 2048)
	private String relativePath;

	@Column(nullable = false, length = 2000)
	private String description;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected SecurityFinding() {
	}

	public SecurityFinding(UUID workflowId, UUID worktreeId, String severity, String ruleId,
			String relativePath, String description) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.worktreeId = worktreeId;
		this.severity = severity;
		this.ruleId = ruleId;
		this.relativePath = relativePath;
		this.description = description;
		this.status = "OPEN";
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getWorktreeId() { return worktreeId; }
	public String getSeverity() { return severity; }
	public String getRuleId() { return ruleId; }
	public String getRelativePath() { return relativePath; }
	public String getDescription() { return description; }
	public String getStatus() { return status; }
	public Instant getCreatedAt() { return createdAt; }
}
