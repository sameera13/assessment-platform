package com.example.engineeringplatform.quality;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.example.engineeringplatform.coding.Artifact;
import com.example.engineeringplatform.coding.ArtifactRepository;
import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import com.example.engineeringplatform.testing.TestExecution;
import com.example.engineeringplatform.testing.TestExecutionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class QualityAgentService {

	private final ExecutionWorktreeRepository worktrees;
	private final ArtifactRepository artifacts;
	private final TestExecutionRepository tests;
	private final SecurityFindingRepository findings;
	private final ReviewReportRepository reports;

	public QualityAgentService(ExecutionWorktreeRepository worktrees, ArtifactRepository artifacts,
			TestExecutionRepository tests, SecurityFindingRepository findings,
			ReviewReportRepository reports) {
		this.worktrees = worktrees;
		this.artifacts = artifacts;
		this.tests = tests;
		this.findings = findings;
		this.reports = reports;
	}

	@Transactional
	public QualityReview review(UUID workflowId, UUID worktreeId) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		if (!worktree.getWorkflowId().equals(workflowId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Worktree belongs to another workflow");
		}
		List<Artifact> changed = artifacts.findByWorkflowIdOrderByCreatedAtAsc(workflowId).stream()
				.filter(artifact -> worktreeId.equals(artifact.getWorktreeId()))
				.toList();
		List<TestExecution> testEvidence = tests.findByWorkflowIdOrderByStartedAtAsc(workflowId).stream()
				.filter(test -> worktreeId.equals(test.getWorktreeId()))
				.toList();
		List<SecurityFinding> scanned = new ArrayList<>();

		Path root = Path.of(worktree.getWorktreeLocation()).toAbsolutePath().normalize();
		for (Artifact artifact : changed) {
			if (artifact.getRelativePath().startsWith(".git")) continue;
			Path target = root.resolve(artifact.getRelativePath()).normalize();
			if (!target.startsWith(root) || !Files.isRegularFile(target)) continue;
			String text;
			try {
				text = Files.readString(target, StandardCharsets.UTF_8);
			} catch (Exception exception) {
				continue;
			}
			scanSecretPatterns(workflowId, worktreeId, artifact.getRelativePath(), text, scanned);
			scanShellPatterns(workflowId, worktreeId, artifact.getRelativePath(), text, scanned);
		}
		findings.saveAll(scanned);

		boolean hasCritical = scanned.stream().anyMatch(finding -> "CRITICAL".equals(finding.getSeverity()));
		boolean hasFailedTests = testEvidence.stream()
				.anyMatch(test -> "FAILED".equals(test.getStatus()) || "TIMEOUT".equals(test.getStatus()));
		boolean hasPassedTest = testEvidence.stream().anyMatch(test -> "PASSED".equals(test.getStatus()));
		String recommendation;
		String summary;
		if (hasCritical) {
			recommendation = "REJECT";
			summary = "Critical security findings are present; human approval must not bypass review.";
		} else if (hasFailedTests) {
			recommendation = "REWORK";
			summary = "Test failures or timeout evidence requires rework.";
		} else if (!hasPassedTest) {
			recommendation = "REWORK";
			summary = "No passing test evidence is available for this worktree.";
		} else {
			recommendation = "APPROVE";
			summary = "Deterministic review found no critical finding and recorded passing test evidence.";
		}
		ReviewReport report = reports.save(new ReviewReport(workflowId, worktreeId,
				recommendation, summary));
		return new QualityReview(report, scanned, changed.size(), testEvidence.size());
	}

	private void scanSecretPatterns(UUID workflowId, UUID worktreeId, String relativePath,
			String text, List<SecurityFinding> findings) {
		String lower = text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
		if (lower.contains("llm_api_key=") || lower.contains("platform_api_token=")
				|| lower.contains("llm_api_key =") || lower.contains("platform_api_token =")
				|| lower.matches(".*\\b(api[_-]?key|secret[_-]?key|password)\\s*=.{8,}.*")
				|| lower.matches(".*\\b(api[_-]?key|secret[_-]?key|password)\\s+=.{8,}.*")) {
			findings.add(new SecurityFinding(workflowId, worktreeId, "CRITICAL",
					"SECRET_IN_SOURCE", relativePath,
					"A probable credential or secret assignment was found in source content."));
		}
	}

	private void scanShellPatterns(UUID workflowId, UUID worktreeId, String relativePath,
			String text, List<SecurityFinding> findings) {
		String lower = text.toLowerCase(Locale.ROOT);
		if (lower.contains("runtime.exec") || lower.contains("processbuilder")
				|| lower.contains("rm -rf") || lower.contains("invoke-expression")
				|| lower.contains("subprocess.run")) {
			findings.add(new SecurityFinding(workflowId, worktreeId, "HIGH",
					"UNSAFE_SHELL_PATTERN", relativePath,
					"A shell execution pattern requires manual security review."));
		}
	}

	public List<SecurityFinding> findings(UUID workflowId) {
		return findings.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}

	public List<ReviewReport> reports(UUID workflowId) {
		return reports.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}

	public record QualityReview(ReviewReport report, List<SecurityFinding> findings,
			int artifactCount, int testCount) {
	}
}
