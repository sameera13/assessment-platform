package com.example.engineeringplatform.shortener;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "click_events")
public class ClickEvent {

	@Id
	private UUID id;

	@Column(name = "short_url_id", nullable = false, updatable = false)
	private UUID shortUrlId;

	@Column(name = "clicked_at", nullable = false, updatable = false)
	private Instant clickedAt;

	@Column(length = 2048)
	private String referrer;

	@Column(name = "device_type", length = 64)
	private String deviceType;

	@Column(length = 64)
	private String browser;

	@Column(name = "operating_system", length = 64)
	private String operatingSystem;

	@Column(name = "country_code", length = 2)
	private String countryCode;

	protected ClickEvent() {
	}

	public ClickEvent(UUID shortUrlId, String referrer, String deviceType,
			String browser, String operatingSystem, String countryCode) {
		this.id = UUID.randomUUID();
		this.shortUrlId = shortUrlId;
		this.clickedAt = Instant.now();
		this.referrer = referrer;
		this.deviceType = deviceType;
		this.browser = browser;
		this.operatingSystem = operatingSystem;
		this.countryCode = countryCode;
	}

	public UUID getId() { return id; }
	public UUID getShortUrlId() { return shortUrlId; }
	public Instant getClickedAt() { return clickedAt; }
	public String getReferrer() { return referrer; }
	public String getDeviceType() { return deviceType; }
	public String getBrowser() { return browser; }
	public String getOperatingSystem() { return operatingSystem; }
	public String getCountryCode() { return countryCode; }
}
