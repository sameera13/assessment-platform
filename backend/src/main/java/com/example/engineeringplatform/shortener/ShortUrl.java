package com.example.engineeringplatform.shortener;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "short_urls")
public class ShortUrl {

	@Id
	private UUID id;

	@Column(name = "original_url", nullable = false, length = 4096)
	private String originalUrl;

	@Column(name = "short_code", nullable = false, length = 64)
	private String shortCode;

	@Column(name = "expires_at")
	private Instant expiresAt;

	@Column(name = "is_active", nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ShortUrl() {
	}

	public ShortUrl(String originalUrl, String shortCode, Instant expiresAt) {
		this.id = UUID.randomUUID();
		this.originalUrl = originalUrl;
		this.shortCode = shortCode;
		this.expiresAt = expiresAt;
		this.active = true;
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}

	public UUID getId() { return id; }
	public String getOriginalUrl() { return originalUrl; }
	public String getShortCode() { return shortCode; }
	public Instant getExpiresAt() { return expiresAt; }
	public boolean isActive() { return active; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }

	public boolean isExpired(Instant now) {
		return expiresAt != null && expiresAt.isBefore(now);
	}

	public void setActive(boolean active) {
		this.active = active;
		this.updatedAt = Instant.now();
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
		this.updatedAt = Instant.now();
	}
}
