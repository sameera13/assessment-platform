package com.example.engineeringplatform.repository;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class RepositoryAnalysisController {

	private final RepositoryAnalysisService service;
	private final ObjectMapper objectMapper;

	public RepositoryAnalysisController(RepositoryAnalysisService service, ObjectMapper objectMapper) {
		this.service = service;
		this.objectMapper = objectMapper;
	}

	@PostMapping("/{id}/analyze")
	ResponseEntity<RepositoryAnalysisResponse> analyze(@PathVariable UUID id) {
		RepositoryAnalysis analysis = service.analyze(id);
		return ResponseEntity.ok(RepositoryAnalysisResponse.from(analysis, readJson(analysis)));
	}

	@GetMapping("/{id}/repository-analysis")
	RepositoryAnalysisResponse latest(@PathVariable UUID id) {
		RepositoryAnalysis analysis = service.latest(id);
		return RepositoryAnalysisResponse.from(analysis, readJson(analysis));
	}

	private JsonNode readJson(RepositoryAnalysis analysis) {
		try {
			return objectMapper.readTree(analysis.getSummaryJson());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Stored repository analysis is invalid", exception);
		}
	}

	record RepositoryAnalysisResponse(UUID id, UUID projectId, String repositoryLocation, String status,
			int filesScanned, JsonNode summary, Instant createdAt) {
		static RepositoryAnalysisResponse from(RepositoryAnalysis analysis, JsonNode summary) {
			return new RepositoryAnalysisResponse(analysis.getId(), analysis.getProjectId(),
					analysis.getRepositoryLocation(), analysis.getStatus(), analysis.getFilesScanned(),
					summary, analysis.getCreatedAt());
		}
	}
}
