package com.example.engineeringplatform.requirement.analysis;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.example.engineeringplatform.requirement.RequirementService;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequirementClarificationService {

	private final RequirementService requirements;
	private final RequirementVersionRepository versions;
	private final RequirementClarificationRepository clarifications;
	private final RequirementAnalysisService analysis;
	private final ObjectMapper objectMapper;

	public RequirementClarificationService(RequirementService requirements,
			RequirementVersionRepository versions, RequirementClarificationRepository clarifications,
			RequirementAnalysisService analysis, ObjectMapper objectMapper) {
		this.requirements = requirements;
		this.versions = versions;
		this.clarifications = clarifications;
		this.analysis = analysis;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public RequirementAnalysis clarify(UUID requirementId, Map<String, String> answers) {
		requirements.find(requirementId);
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Requirement has no version"));

		LinkedHashMap<String, String> normalizedAnswers = new LinkedHashMap<>();
		answers.entrySet().stream()
				.filter(entry -> entry.getKey() != null && !entry.getKey().isBlank()
						&& entry.getValue() != null && !entry.getValue().isBlank())
				.forEach(entry -> normalizedAnswers.put(entry.getKey().trim(), entry.getValue().trim()));
		if (normalizedAnswers.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one clarification answer is required");
		}

		String answersJson;
		StringBuilder revisedText = new StringBuilder(latest.getInputText().trim());
		revisedText.append("\n\nClarifications:");
		for (Map.Entry<String, String> answer : normalizedAnswers.entrySet()) {
			revisedText.append("\n- ").append(answer.getKey()).append(": ").append(answer.getValue());
		}
		try {
			answersJson = objectMapper.writeValueAsString(normalizedAnswers);
		} catch (JacksonException exception) {
			throw new IllegalStateException("Could not serialize clarification answers", exception);
		}

		RequirementVersion revised = requirements.revise(requirementId, latest.getVersionNumber(),
				revisedText.toString(), "User clarification");
		clarifications.save(new RequirementClarification(requirementId, latest.getVersionNumber(),
				revised.getVersionNumber(), answersJson));
		return analysis.analyze(requirementId);
	}
}
