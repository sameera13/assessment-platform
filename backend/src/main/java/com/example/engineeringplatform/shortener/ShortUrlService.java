package com.example.engineeringplatform.shortener;

import java.net.URI;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShortUrlService {

	private static final String CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
	private static final SecureRandom RANDOM = new SecureRandom();

	private final ShortUrlRepository urls;
	private final ClickEventRepository clicks;

	public ShortUrlService(ShortUrlRepository urls, ClickEventRepository clicks) {
		this.urls = urls;
		this.clicks = clicks;
	}

	@Transactional
	public ShortUrl create(String originalUrl, String customAlias, Instant expiresAt) {
		validateOriginalUrl(originalUrl);
		if (expiresAt != null && expiresAt.isBefore(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Expiration must be in the future");
		}
		String code;
		if (customAlias == null || customAlias.isBlank()) {
			code = generateUniqueCode();
		} else {
			code = customAlias.trim();
			validateAlias(code);
			if (urls.existsByShortCode(code)) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Short code is already in use");
			}
		}
		return urls.save(new ShortUrl(originalUrl.trim(), code, expiresAt));
	}

	@Transactional(readOnly = true)
	public Page<ShortUrl> list(int page, int size) {
		return urls.findAll(PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"))));
	}

	@Transactional(readOnly = true)
	public ShortUrl get(UUID id) {
		return urls.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found"));
	}

	@Transactional
	public ShortUrl update(UUID id, Boolean active, Instant expiresAt) {
		ShortUrl url = get(id);
		if (expiresAt != null && expiresAt.isBefore(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Expiration must be in the future");
		}
		if (active != null) url.setActive(active);
		if (expiresAt != null) url.setExpiresAt(expiresAt);
		return urls.save(url);
	}

	@Transactional
	public void deactivate(UUID id) {
		ShortUrl url = get(id);
		url.setActive(false);
		urls.save(url);
	}

	@Transactional
	public RedirectTarget resolveRedirect(String shortCode, String referrer,
			String userAgent) {
		ShortUrl url = urls.findByShortCode(shortCode)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Short URL not found"));
		if (!url.isActive()) {
			throw new ResponseStatusException(HttpStatus.GONE, "Short URL is inactive");
		}
		if (url.isExpired(Instant.now())) {
			throw new ResponseStatusException(HttpStatus.GONE, "Short URL has expired");
		}
		clicks.save(new ClickEvent(url.getId(), referrer,
				detectDevice(userAgent), detectBrowser(userAgent),
				detectOperatingSystem(userAgent), null));
		return new RedirectTarget(url.getOriginalUrl());
	}

	public Analytics analytics(UUID id) {
		ShortUrl url = get(id);
		List<ClickEvent> recent = clicks.findByShortUrlIdOrderByClickedAtDesc(id);
		long total = clicks.countByShortUrlId(id);
		return new Analytics(url.getId(), url.getShortCode(), total,
				recent.stream().limit(100).toList());
	}

	private void validateOriginalUrl(String originalUrl) {
		if (originalUrl == null || originalUrl.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Original URL is required");
		}
		URI uri;
		try {
			uri = URI.create(originalUrl.trim());
		} catch (RuntimeException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid original URL");
		}
		if (!Set.of("http", "https").contains(uri.getScheme())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Only HTTP and HTTPS URLs are accepted");
		}
		if (uri.getHost() == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Original URL must contain a host");
		}
	}

	private void validateAlias(String alias) {
		if (!alias.matches("[A-Za-z0-9_-]{3,64}")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Custom alias must be 3-64 URL-safe characters");
		}
	}

	private String generateUniqueCode() {
		for (int attempt = 0; attempt < 20; attempt++) {
			StringBuilder code = new StringBuilder(8);
			for (int i = 0; i < 8; i++) {
				code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
			}
			if (!urls.existsByShortCode(code.toString())) return code.toString();
		}
		throw new ResponseStatusException(HttpStatus.CONFLICT,
				"Could not allocate a unique short code");
	}

	private String detectDevice(String userAgent) {
		if (userAgent == null) return "unknown";
		String value = userAgent.toLowerCase(Locale.ROOT);
		if (value.contains("mobile") || value.contains("android") || value.contains("iphone")) return "mobile";
		return "desktop";
	}

	private String detectBrowser(String userAgent) {
		if (userAgent == null) return "unknown";
		String value = userAgent.toLowerCase(Locale.ROOT);
		if (value.contains("edg")) return "Edge";
		if (value.contains("chrome")) return "Chrome";
		if (value.contains("firefox")) return "Firefox";
		if (value.contains("safari")) return "Safari";
		return "Other";
	}

	private String detectOperatingSystem(String userAgent) {
		if (userAgent == null) return "unknown";
		String value = userAgent.toLowerCase(Locale.ROOT);
		if (value.contains("windows")) return "Windows";
		if (value.contains("android")) return "Android";
		if (value.contains("iphone") || value.contains("ipad")) return "iOS";
		if (value.contains("mac os")) return "macOS";
		if (value.contains("linux")) return "Linux";
		return "Other";
	}

	public record RedirectTarget(String originalUrl) {
	}

	public record Analytics(UUID id, String shortCode, long totalClicks,
			List<ClickEvent> recentClicks) {
	}
}
