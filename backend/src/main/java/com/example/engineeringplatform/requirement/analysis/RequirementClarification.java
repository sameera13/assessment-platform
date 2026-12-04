package com.example.engineeringplatform.requirement.analysis;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "requirement_clarifications")
public class RequirementClarification {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "from_version_number", nullable = false, updatable = false)
	private int fromVersionNumber;

	@Column(name = "to_version_number", nullable = false, updatable = false)
	private int toVersionNumber;

	@Column(name = "answers_json", nullable = false, updatable = false, columnDefinition = "text")
	private String answersJson;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected RequirementClarification() {
	}

	public RequirementClarification(UUID requirementId, int fromVersionNumber, int toVersionNumber,
			String answersJson) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.fromVersionNumber = fromVersionNumber;
		this.toVersionNumber = toVersionNumber;
		this.answersJson = answersJson;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getRequirementId() { return requirementId; }
	public int getFromVersionNumber() { return fromVersionNumber; }
	public int getToVersionNumber() { return toVersionNumber; }
	public String getAnswersJson() { return answersJson; }
	public Instant getCreatedAt() { return createdAt; }
}
