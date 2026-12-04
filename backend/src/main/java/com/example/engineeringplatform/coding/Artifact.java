package com.example.engineeringplatform.coding;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "artifacts")
public class Artifact {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "worktree_id", updatable = false)
	private UUID worktreeId;

	@Column(name = "artifact_type", nullable = false, length = 64)
	private String artifactType;

	@Column(name = "relative_path", nullable = false, length = 2048)
	private String relativePath;

	@Column(nullable = false, length = 64)
	private String sha256;

	@Column(nullable = false, length = 16)
	private String operation;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected Artifact() {
	}

	public Artifact(UUID workflowId, UUID worktreeId, String artifactType,
			String relativePath, String sha256, String operation) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.worktreeId = worktreeId;
		this.artifactType = artifactType;
		this.relativePath = relativePath;
		this.sha256 = sha256;
		this.operation = operation;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getWorktreeId() { return worktreeId; }
	public String getArtifactType() { return artifactType; }
	public String getRelativePath() { return relativePath; }
	public String getSha256() { return sha256; }
	public String getOperation() { return operation; }
	public Instant getCreatedAt() { return createdAt; }
}
