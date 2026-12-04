package com.example.engineeringplatform.project;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "projects")
public class Project {

	@Id
	private UUID id;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(name = "repository_location", nullable = false, length = 2048)
	private String repositoryLocation;

	@Column(name = "default_branch", nullable = false, length = 255)
	private String defaultBranch;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected Project() {
	}

	public Project(String name, String repositoryLocation, String defaultBranch) {
		this.id = UUID.randomUUID();
		this.name = requireText(name, "name");
		this.repositoryLocation = requireText(repositoryLocation, "repositoryLocation");
		this.defaultBranch = requireText(defaultBranch, "defaultBranch");
		this.createdAt = Instant.now();
	}

	private static String requireText(String value, String field) {
		Objects.requireNonNull(value, field + " is required");
		if (value.isBlank()) {
			throw new IllegalArgumentException(field + " must not be blank");
		}
		return value;
	}

	public UUID getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getRepositoryLocation() {
		return repositoryLocation;
	}

	public String getDefaultBranch() {
		return defaultBranch;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
