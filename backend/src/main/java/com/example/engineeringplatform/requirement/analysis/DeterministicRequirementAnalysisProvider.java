package com.example.engineeringplatform.requirement.analysis;

import java.util.ArrayList;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class DeterministicRequirementAnalysisProvider implements RequirementAnalysisProvider {

	@Override
	public NormalizedRequirement analyze(String originalText) {
		String text = originalText.strip();
		String lower = text.toLowerCase(Locale.ROOT);

		String category = classify(lower);
		String title = titleFrom(text);
		ArrayList<String> ambiguities = new ArrayList<>();
		ArrayList<String> assumptions = new ArrayList<>();
		ArrayList<String> risks = new ArrayList<>();

		boolean hasClarifications = lower.contains("clarifications:");
		if (!hasClarifications && lower.matches(".*\\b(security|secure|safer|more secure)\\b.*")) {
			ambiguities.add("Which security improvements are required: authentication, authorization, rate limiting, access restrictions, malicious-destination screening, or another control?");
			risks.add("Implementing unspecified security controls may materially change behavior.");
		}
		if (lower.matches(".*\\b(better|fast|efficient|robust|improve|optimize)\\b.*")) {
			ambiguities.add("The requested improvement does not define a measurable target or threshold.");
		}
		if (lower.matches(".*\\b(some|appropriate|as needed|when needed|securely)\\b.*")) {
			ambiguities.add("The requirement uses vague wording that does not define concrete behavior.");
		}
		if (lower.contains("add") || lower.contains("build") || lower.contains("create")) {
			assumptions.add("The change is in the registered project repository.");
		} else if (lower.contains("fix") || lower.contains("bug")) {
			assumptions.add("A reproducible failure or defect report is available.");
		}

		ArrayList<String> functional = new ArrayList<>();
		functional.add("Implement the behavior described by the submitted requirement.");
		if (!ambiguities.isEmpty()) {
			functional.add("Pause implementation until identified ambiguities receive explicit decisions.");
		}

		ArrayList<String> nonFunctional = new ArrayList<>();
		nonFunctional.add("Preserve existing behavior outside the requested scope.");
		nonFunctional.add("Execute real validation and retain traceable evidence.");

		ArrayList<String> acceptance = new ArrayList<>();
		acceptance.add("The implementation addresses the submitted requirement's explicitly defined behavior.");
		acceptance.add("Relevant tests pass and failures are reported with evidence.");
		if (!ambiguities.isEmpty()) {
			acceptance.add("No unresolved high-impact ambiguity is silently treated as a requirement.");
		}

		String status = ambiguities.isEmpty() ? "ANALYZED" : "AWAITING_CLARIFICATION";
		String summary = "Deterministic normalization of the submitted requirement. No external model or repository assumptions were used.";
		return new NormalizedRequirement(title, category, summary, functional, nonFunctional, acceptance,
				ambiguities, assumptions, risks, status);
	}

	private String classify(String lower) {
		if (lower.contains("fix") || lower.contains("bug") || lower.contains("defect")) return "BUG_FIX";
		if (lower.contains("refactor") || lower.contains("clean up")) return "REFACTORING";
		if (lower.contains("test") || lower.contains("coverage")) return "TESTING";
		if (lower.contains("document") || lower.contains("readme")) return "DOCUMENTATION";
		if (lower.contains("secure") || lower.contains("add") || lower.contains("support")
				|| lower.contains("implement") || lower.contains("create") || lower.contains("build")) {
			return "ENHANCEMENT";
		}
		return "GREENFIELD";
	}

	private String titleFrom(String text) {
		String normalized = text.replaceAll("\\s+", " ").trim();
		if (normalized.length() <= 200) return normalized;
		return normalized.substring(0, 197) + "...";
	}
}
