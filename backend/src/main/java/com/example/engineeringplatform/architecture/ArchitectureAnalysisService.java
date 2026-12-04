package com.example.engineeringplatform.architecture;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import com.example.engineeringplatform.requirement.Requirement;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementAnalysis;
import com.example.engineeringplatform.requirement.analysis.RequirementAnalysisService;
import com.example.engineeringplatform.repository.RepositoryAnalysis;
import com.example.engineeringplatform.repository.RepositoryAnalysisService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ArchitectureAnalysisService {

	private final RequirementRepository requirements;
	private final RequirementVersionRepository versions;
	private final RequirementAnalysisService requirementAnalyses;
	private final RepositoryAnalysisService repositoryAnalyses;
	private final ArchitectureAnalysisRepository analyses;
	private final ObjectMapper objectMapper;

	public ArchitectureAnalysisService(RequirementRepository requirements,
			RequirementVersionRepository versions, RequirementAnalysisService requirementAnalyses,
			RepositoryAnalysisService repositoryAnalyses, ArchitectureAnalysisRepository analyses,
			ObjectMapper objectMapper) {
		this.requirements = requirements;
		this.versions = versions;
		this.requirementAnalyses = requirementAnalyses;
		this.repositoryAnalyses = repositoryAnalyses;
		this.analyses = analyses;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public ArchitectureAnalysis analyze(UUID requirementId) {
		Requirement requirement = requirements.findById(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Requirement has no version"));

		ArchitectureAnalysis existing = analyses.findByRequirementVersionId(latest.getId()).orElse(null);
		if (existing != null) {
			return existing;
		}

		RequirementAnalysis requirementAnalysis = requirementAnalyses.find(requirementId);
		if ("AWAITING_CLARIFICATION".equals(requirementAnalysis.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Architecture analysis is paused until requirement clarifications are resolved");
		}
		RepositoryAnalysis repositoryAnalysis = repositoryAnalyses.latest(requirement.getProjectId());

		JsonNode repositorySummary = readJson(repositoryAnalysis.getSummaryJson(), "repository");
		JsonNode requirementNormalized = readJson(requirementAnalysis.getNormalizedJson(), "requirement");

		List<String> impacted = new ArrayList<>();
		if (!repositorySummary.path("likelyApis").isEmpty()) impacted.add("API/controller layer");
		if (!repositorySummary.path("likelyModels").isEmpty()) impacted.add("Persistence/domain model");
		if (!repositorySummary.path("likelyTests").isEmpty()) impacted.add("Existing test suite");
		if (repositorySummary.path("topLevelEntries").toString().contains("frontend")) impacted.add("Frontend");
		if (impacted.isEmpty()) impacted.add("Baseline application modules");

		List<String> decisions = new ArrayList<>();
		decisions.add("Preserve existing architecture unless the requirement requires a boundary change.");
		decisions.add("Implement only task-scoped changes inside an isolated repository worktree.");
		decisions.add("Run real tests before recommending completion.");
		if (impacted.contains("Persistence/domain model")) {
			decisions.add("Review database migrations for backward compatibility.");
		}

		List<String> risks = new ArrayList<>();
		riskText(repositorySummary, "risks", risks);
		riskText(requirementNormalized, "risks", risks);
		if (risks.isEmpty()) risks.add("No repository-specific risk was identified by deterministic analysis.");

		LinkedHashMap<String, Object> summary = new LinkedHashMap<>();
		summary.put("architecture", "Modular, reviewable change plan");
		summary.put("requirementTitle", requirementAnalysis.getTitle());
		summary.put("impactedComponents", impacted);
		summary.put("proposedChanges", List.of(
				"Identify the smallest set of affected modules.",
				"Update explicit interfaces or contracts only where required.",
				"Add or adjust regression tests.",
				"Preserve existing behavior outside the acceptance criteria."));
		summary.put("architectureDecisions", decisions);
		summary.put("databaseImpact", impacted.contains("Persistence/domain model")
				? "Possible database/model/migration changes require review."
				: "No database impact identified without further repository evidence.");
		summary.put("apiImpact", impacted.contains("API/controller layer")
				? "API contracts or handlers may need updating."
				: "No API impact identified without further repository evidence.");
		summary.put("frontendImpact", impacted.contains("Frontend")
				? "Frontend modules may need updating."
				: "No frontend impact identified.");
		summary.put("risks", risks);
		summary.put("humanApprovalRequired", true);

		String json;
		try {
			json = objectMapper.writeValueAsString(summary);
		} catch (JacksonException exception) {
			throw new IllegalStateException("Could not serialize architecture analysis", exception);
		}
		return analyses.save(new ArchitectureAnalysis(requirementId, latest.getId(),
				requirement.getProjectId(), repositoryAnalysis.getId(), "ANALYZED", json));
	}

	public ArchitectureAnalysis find(UUID requirementId) {
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		return analyses.findByRequirementVersionId(latest.getId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Architecture has not been analyzed"));
	}

	private JsonNode readJson(String json, String kind) {
		try {
			return objectMapper.readTree(json);
		} catch (JacksonException exception) {
			throw new IllegalStateException("Stored " + kind + " analysis is invalid", exception);
		}
	}

	private void riskText(JsonNode node, String field, List<String> risks) {
		JsonNode values = node.path(field);
		if (values.isArray()) {
			values.forEach(value -> {
				String text = value.isTextual() ? value.asText() : value.toString();
				if (!risks.contains(text)) risks.add(text);
			});
		}
	}
}
