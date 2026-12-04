package com.example.engineeringplatform.requirement.analysis;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/requirements")
public class RequirementClarificationController {

	private final RequirementClarificationService service;
	private final ObjectMapper objectMapper;

	public RequirementClarificationController(RequirementClarificationService service, ObjectMapper objectMapper) {
		this.service = service;
		this.objectMapper = objectMapper;
	}

	@PostMapping("/{id}/clarify")
	ResponseEntity<RequirementAnalysisController.AnalysisResponse> clarify(@PathVariable UUID id,
			@Valid @RequestBody ClarifyRequest request) {
		RequirementAnalysis analysis = service.clarify(id, request.answers());
		JsonNode normalized;
		try {
			normalized = objectMapper.readTree(analysis.getNormalizedJson());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Stored requirement analysis is invalid", exception);
		}
		return ResponseEntity.ok(RequirementAnalysisController.AnalysisResponse
				.from(analysis, normalized));
	}

	record ClarifyRequest(@NotEmpty Map<String, String> answers) {
	}
}
