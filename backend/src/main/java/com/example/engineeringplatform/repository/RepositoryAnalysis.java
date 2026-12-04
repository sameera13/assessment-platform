package com.example.engineeringplatform.repository;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "repository_analysis")
public class RepositoryAnalysis {

	@Id
	private UUID id;

	@Column(name = "project_id", nullable = false, updatable = false)
	private UUID projectId;

	@Column(name = "repository_location", nullable = false, updatable = false, length = 2048)
	private String repositoryLocation;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "summary_json", nullable = false, columnDefinition = "text")
	private String summaryJson;

	@Column(name = "files_scanned", nullable = false)
	private int filesScanned;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected RepositoryAnalysis() {
	}

	public RepositoryAnalysis(UUID projectId, String repositoryLocation, String status,
			String summaryJson, int filesScanned) {
		this.id = UUID.randomUUID();
		this.projectId = projectId;
		this.repositoryLocation = repositoryLocation;
		this.status = status;
		this.summaryJson = summaryJson;
		this.filesScanned = filesScanned;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getProjectId() { return projectId; }
	public String getRepositoryLocation() { return repositoryLocation; }
	public String getStatus() { return status; }
	public String getSummaryJson() { return summaryJson; }
	public int getFilesScanned() { return filesScanned; }
	public Instant getCreatedAt() { return createdAt; }
}
