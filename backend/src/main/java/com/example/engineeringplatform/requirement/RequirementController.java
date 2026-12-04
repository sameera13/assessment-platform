package com.example.engineeringplatform.requirement;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/requirements")
class RequirementController {

	private final RequirementService service;
	private final RequirementVersionRepository versions;

	RequirementController(RequirementService service, RequirementVersionRepository versions) {
		this.service = service;
		this.versions = versions;
	}

	@PostMapping
	ResponseEntity<RequirementResponse> submit(@Valid @RequestBody SubmitRequirementRequest request) {
		Requirement requirement = service.submit(request.projectId(), request.originalText());
		return ResponseEntity.created(URI.create("/api/requirements/" + requirement.getId()))
				.body(RequirementResponse.from(requirement));
	}

	@GetMapping("/{id}")
	RequirementResponse get(@PathVariable UUID id) {
		return RequirementResponse.from(service.find(id));
	}

	@GetMapping("/{id}/versions")
	VersionPage versions(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be non-negative and size must be 1-100");
		}
		service.find(id);
		Page<RequirementVersion> results = versions.findByRequirementId(id,
				PageRequest.of(page, size, Sort.by("versionNumber")));
		return new VersionPage(results.getContent().stream().map(VersionResponse::from).toList(),
				results.getNumber(), results.getSize(), results.getTotalElements(), results.getTotalPages());
	}

	@PostMapping("/{id}/versions")
	public ResponseEntity<VersionResponse> revise(@PathVariable UUID id, @Valid @RequestBody ReviseRequirementRequest request) {
		RequirementVersion version = service.revise(id, request.expectedVersion(), request.inputText(),
				request.changeReason());
		return ResponseEntity.created(URI.create("/api/requirements/" + id + "/versions/" + version.getVersionNumber()))
				.body(VersionResponse.from(version));
	}

	@GetMapping("/{id}/versions/{number}")
	VersionResponse getVersion(@PathVariable UUID id, @PathVariable int number) {
		return versions.findByRequirementIdAndVersionNumber(id, number).map(VersionResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement version not found"));
	}

	record SubmitRequirementRequest(@NotNull UUID projectId, @NotBlank @Size(max = 10000) String originalText) {
	}

	record ReviseRequirementRequest(@NotNull @Min(1) Integer expectedVersion,
			@NotBlank @Size(max = 10000) String inputText, @NotBlank @Size(max = 1000) String changeReason) {
	}

	record RequirementResponse(UUID id, UUID projectId, String originalText, String status, Instant createdAt) {
		static RequirementResponse from(Requirement requirement) {
			return new RequirementResponse(requirement.getId(), requirement.getProjectId(),
					requirement.getOriginalText(), requirement.getStatus(), requirement.getCreatedAt());
		}
	}

	record VersionResponse(UUID id, int versionNumber, String inputText, String changeReason, Instant createdAt) {
		static VersionResponse from(RequirementVersion version) {
			return new VersionResponse(version.getId(), version.getVersionNumber(), version.getInputText(),
					version.getChangeReason(), version.getCreatedAt());
		}
	}

	record VersionPage(List<VersionResponse> items, int page, int size, long totalElements, int totalPages) {
	}
}
