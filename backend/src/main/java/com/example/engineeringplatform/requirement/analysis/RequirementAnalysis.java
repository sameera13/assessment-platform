package com.example.engineeringplatform.requirement.analysis;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "requirement_analysis")
public class RequirementAnalysis {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "requirement_version_id", nullable = false, updatable = false)
	private UUID requirementVersionId;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(nullable = false, length = 32)
	private String category;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(nullable = false, length = 2000)
	private String summary;

	@Column(name = "normalized_json", nullable = false, columnDefinition = "text")
	private String normalizedJson;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected RequirementAnalysis() {
	}

	public RequirementAnalysis(UUID requirementId, UUID requirementVersionId, String title, String category,
			String status, String summary, String normalizedJson) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.requirementVersionId = requirementVersionId;
		this.title = title;
		this.category = category;
		this.status = status;
		this.summary = summary;
		this.normalizedJson = normalizedJson;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getRequirementId() { return requirementId; }
	public UUID getRequirementVersionId() { return requirementVersionId; }
	public String getTitle() { return title; }
	public String getCategory() { return category; }
	public String getStatus() { return status; }
	public String getSummary() { return summary; }
	public String getNormalizedJson() { return normalizedJson; }
	public Instant getCreatedAt() { return createdAt; }
}
