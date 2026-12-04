package com.example.engineeringplatform.architecture;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "architecture_analysis")
public class ArchitectureAnalysis {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "requirement_version_id", nullable = false, updatable = false)
	private UUID requirementVersionId;

	@Column(name = "project_id", nullable = false, updatable = false)
	private UUID projectId;

	@Column(name = "repository_analysis_id", nullable = false, updatable = false)
	private UUID repositoryAnalysisId;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "summary_json", nullable = false, columnDefinition = "text")
	private String summaryJson;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected ArchitectureAnalysis() {
	}

	public ArchitectureAnalysis(UUID requirementId, UUID requirementVersionId, UUID projectId,
			UUID repositoryAnalysisId, String status, String summaryJson) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.requirementVersionId = requirementVersionId;
		this.projectId = projectId;
		this.repositoryAnalysisId = repositoryAnalysisId;
		this.status = status;
		this.summaryJson = summaryJson;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getRequirementId() { return requirementId; }
	public UUID getRequirementVersionId() { return requirementVersionId; }
	public UUID getProjectId() { return projectId; }
	public UUID getRepositoryAnalysisId() { return repositoryAnalysisId; }
	public String getStatus() { return status; }
	public String getSummaryJson() { return summaryJson; }
	public Instant getCreatedAt() { return createdAt; }
}
