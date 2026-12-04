package com.example.engineeringplatform.requirement.analysis;

import java.util.UUID;

import com.example.engineeringplatform.requirement.Requirement;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequirementAnalysisService {

	private final RequirementRepository requirements;
	private final RequirementVersionRepository versions;
	private final RequirementAnalysisRepository analyses;
	private final RequirementAnalysisProvider provider;
	private final ObjectMapper objectMapper;

	public RequirementAnalysisService(RequirementRepository requirements, RequirementVersionRepository versions,
			RequirementAnalysisRepository analyses, RequirementAnalysisProvider provider, ObjectMapper objectMapper) {
		this.requirements = requirements;
		this.versions = versions;
		this.analyses = analyses;
		this.provider = provider;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public RequirementAnalysis analyze(UUID requirementId) {
		Requirement requirement = requirements.findById(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Requirement has no version"));

		RequirementAnalysis existing = analyses.findByRequirementVersionId(latest.getId()).orElse(null);
		if (existing != null) {
			return existing;
		}

		RequirementAnalysisProvider.NormalizedRequirement normalized = provider.analyze(latest.getInputText());
		String normalizedJson;
		try {
			normalizedJson = objectMapper.writeValueAsString(normalized);
		} catch (JacksonException exception) {
			throw new IllegalStateException("Could not serialize requirement analysis", exception);
		}

		RequirementAnalysis analysis = analyses.save(new RequirementAnalysis(requirementId, latest.getId(),
				normalized.title(), normalized.category(), normalized.status(), normalized.summary(), normalizedJson));
		requirement.setStatus(normalized.status());
		return analysis;
	}

	public RequirementAnalysis find(UUID requirementId) {
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		return analyses.findByRequirementVersionId(latest.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Requirement has not been analyzed"));
	}
}
