package com.example.engineeringplatform.shortener;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ShortUrlController {

	private final ShortUrlService service;

	public ShortUrlController(ShortUrlService service) {
		this.service = service;
	}

	@PostMapping("/api/urls")
	ResponseEntity<ShortUrlResponse> create(@Valid @RequestBody CreateRequest request) {
		ShortUrl url = service.create(request.originalUrl(), request.customAlias(), request.expiresAt());
		return ResponseEntity.status(HttpStatus.CREATED).body(ShortUrlResponse.from(url));
	}

	@GetMapping("/api/urls")
	Page<ShortUrlResponse> list(@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (page < 0 || size < 1 || size > 100) {
			throw new org.springframework.web.server.ResponseStatusException(
					HttpStatus.BAD_REQUEST, "Invalid pagination");
		}
		return service.list(page, size).map(ShortUrlResponse::from);
	}

	@GetMapping("/api/urls/{id}")
	ShortUrlResponse get(@PathVariable UUID id) {
		return ShortUrlResponse.from(service.get(id));
	}

	@PatchMapping("/api/urls/{id}")
	ShortUrlResponse update(@PathVariable UUID id, @RequestBody UpdateRequest request) {
		return ShortUrlResponse.from(service.update(id, request.active(), request.expiresAt()));
	}

	@DeleteMapping("/api/urls/{id}")
	ResponseEntity<Void> deactivate(@PathVariable UUID id) {
		service.deactivate(id);
		return ResponseEntity.noContent().build();
	}

	@GetMapping("/api/urls/{id}/analytics")
	ShortUrlService.Analytics analytics(@PathVariable UUID id) {
		return service.analytics(id);
	}

	@GetMapping("/{shortCode}")
	ResponseEntity<Void> redirect(@PathVariable String shortCode,
			@RequestHeader(value = "Referer", required = false) String referrer,
			@RequestHeader(value = "User-Agent", required = false) String userAgent) {
		ShortUrlService.RedirectTarget target = service.resolveRedirect(shortCode, referrer, userAgent);
		HttpHeaders headers = new HttpHeaders();
		headers.setLocation(URI.create(target.originalUrl()));
		return new ResponseEntity<>(headers, HttpStatus.FOUND);
	}

	@GetMapping("/r/{shortCode}")
	ResponseEntity<Void> redirectViaR(@PathVariable String shortCode,
			@RequestHeader(value = "Referer", required = false) String referrer,
			@RequestHeader(value = "User-Agent", required = false) String userAgent) {
		return redirect(shortCode, referrer, userAgent);
	}

	record CreateRequest(@NotBlank @Size(max = 4096) String originalUrl,
			@Size(max = 64) String customAlias, Instant expiresAt) {
	}

	record UpdateRequest(Boolean active, Instant expiresAt) {
	}

	record ShortUrlResponse(UUID id, String originalUrl, String shortCode, Instant expiresAt,
			boolean active, Instant createdAt, Instant updatedAt) {
		static ShortUrlResponse from(ShortUrl url) {
			return new ShortUrlResponse(url.getId(), url.getOriginalUrl(), url.getShortCode(),
					url.getExpiresAt(), url.isActive(), url.getCreatedAt(), url.getUpdatedAt());
		}
	}
}
