package com.example.engineeringplatform.requirement;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "requirement_versions")
public class RequirementVersion {

	@Id
	private UUID id;

	@Column(name = "requirement_id", nullable = false, updatable = false)
	private UUID requirementId;

	@Column(name = "version_number", nullable = false, updatable = false)
	private int versionNumber;

	@Column(name = "input_text", nullable = false, updatable = false, columnDefinition = "text")
	private String inputText;

	@Column(name = "change_reason", updatable = false, length = 1000)
	private String changeReason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected RequirementVersion() {
	}

	RequirementVersion(Requirement requirement) {
		this(requirement.getId(), 1, requirement.getOriginalText(), null);
	}

	RequirementVersion(UUID requirementId, int versionNumber, String inputText, String changeReason) {
		this.id = UUID.randomUUID();
		this.requirementId = requirementId;
		this.versionNumber = versionNumber;
		this.inputText = inputText;
		this.changeReason = changeReason;
		this.createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public int getVersionNumber() {
		return versionNumber;
	}

	public String getInputText() {
		return inputText;
	}

	public String getChangeReason() {
		return changeReason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
