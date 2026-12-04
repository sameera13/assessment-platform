package com.example.engineeringplatform.requirement.analysis;

import java.util.List;

public interface RequirementAnalysisProvider {
	NormalizedRequirement analyze(String originalText);

	record NormalizedRequirement(String title, String category, String summary, List<String> functionalRequirements,
			List<String> nonFunctionalRequirements, List<String> acceptanceCriteria, List<String> ambiguities,
			List<String> assumptions, List<String> risks, String status) {
	}
}
