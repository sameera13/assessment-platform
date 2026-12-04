package com.example.engineeringplatform.requirement.analysis;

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
public class RequirementAnalysisController {

	private final RequirementAnalysisService service;
	private final ObjectMapper objectMapper;

	public RequirementAnalysisController(RequirementAnalysisService service, ObjectMapper objectMapper) {
		this.service = service;
		this.objectMapper = objectMapper;
	}

	@PostMapping("/{id}/analyze")
	ResponseEntity<AnalysisResponse> analyze(@PathVariable UUID id) {
		RequirementAnalysis analysis = service.analyze(id);
		return ResponseEntity.ok(AnalysisResponse.from(analysis, readNormalized(analysis)));
	}

	@GetMapping("/{id}/analysis")
	AnalysisResponse get(@PathVariable UUID id) {
		RequirementAnalysis analysis = service.find(id);
		return AnalysisResponse.from(analysis, readNormalized(analysis));
	}

	private JsonNode readNormalized(RequirementAnalysis analysis) {
		try {
			return objectMapper.readTree(analysis.getNormalizedJson());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Stored requirement analysis is invalid", exception);
		}
	}

	record AnalysisResponse(UUID id, UUID requirementId, UUID requirementVersionId, String title, String category,
			String status, String summary, JsonNode normalized, Instant createdAt) {
		static AnalysisResponse from(RequirementAnalysis analysis, JsonNode normalized) {
			return new AnalysisResponse(analysis.getId(), analysis.getRequirementId(),
					analysis.getRequirementVersionId(), analysis.getTitle(), analysis.getCategory(),
					analysis.getStatus(), analysis.getSummary(), normalized, analysis.getCreatedAt());
		}
	}
}
