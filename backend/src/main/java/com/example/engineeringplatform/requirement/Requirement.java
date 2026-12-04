package com.example.engineeringplatform.requirement;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "requirements")
public class Requirement {

	@Id
	private UUID id;

	@Column(name = "project_id", nullable = false, updatable = false)
	private UUID projectId;

	@Column(name = "original_text", nullable = false, updatable = false, columnDefinition = "text")
	private String originalText;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected Requirement() {
	}

	Requirement(UUID projectId, String originalText) {
		this.id = UUID.randomUUID();
		this.projectId = projectId;
		this.originalText = originalText;
		this.status = "SUBMITTED";
		this.createdAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public UUID getProjectId() {
		return projectId;
	}

	public String getOriginalText() {
		return originalText;
	}

	public String getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setStatus(String status) {
		this.status = status;
	}
}
