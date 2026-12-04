package com.example.engineeringplatform.architecture;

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
@RequestMapping("/api/requirements")
public class ArchitectureAnalysisController {

	private final ArchitectureAnalysisService service;
	private final ObjectMapper objectMapper;

	public ArchitectureAnalysisController(ArchitectureAnalysisService service, ObjectMapper objectMapper) {
		this.service = service;
		this.objectMapper = objectMapper;
	}

	@PostMapping("/{id}/architecture")
	ResponseEntity<ArchitectureResponse> analyze(@PathVariable UUID id) {
		ArchitectureAnalysis analysis = service.analyze(id);
		return ResponseEntity.ok(ArchitectureResponse.from(analysis, readJson(analysis)));
	}

	@GetMapping("/{id}/architecture")
	ArchitectureResponse get(@PathVariable UUID id) {
		ArchitectureAnalysis analysis = service.find(id);
		return ArchitectureResponse.from(analysis, readJson(analysis));
	}

	private JsonNode readJson(ArchitectureAnalysis analysis) {
		try {
			return objectMapper.readTree(analysis.getSummaryJson());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Stored architecture analysis is invalid", exception);
		}
	}

	record ArchitectureResponse(UUID id, UUID requirementId, UUID requirementVersionId, UUID projectId,
			UUID repositoryAnalysisId, String status, JsonNode summary, Instant createdAt) {
		static ArchitectureResponse from(ArchitectureAnalysis analysis, JsonNode summary) {
			return new ArchitectureResponse(analysis.getId(), analysis.getRequirementId(),
					analysis.getRequirementVersionId(), analysis.getProjectId(),
					analysis.getRepositoryAnalysisId(), analysis.getStatus(), summary, analysis.getCreatedAt());
		}
	}
}
