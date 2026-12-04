package com.example.engineeringplatform.quality;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.coding.Artifact;
import com.example.engineeringplatform.coding.ArtifactRepository;
import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import com.example.engineeringplatform.testing.TestExecution;
import com.example.engineeringplatform.testing.TestExecutionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class QualityAgentServiceTests {

	@TempDir
	Path temp;

	@Test
	void findsSecretAndShellRiskAndRequiresRework() throws Exception {
		UUID workflowId = UUID.randomUUID();
		UUID worktreeId = UUID.randomUUID();
		Path worktreeLocation = temp.resolve("worktree");
		Files.createDirectories(worktreeLocation);
		Files.writeString(worktreeLocation.resolve("config.txt"),
				"PLATFORM_API_TOKEN = supersecretvalue\nRuntime.exec(\"ls\")\n",
				StandardCharsets.UTF_8);

		ExecutionWorktree worktree = new ExecutionWorktree(workflowId, UUID.randomUUID(),
				"agent/test", worktreeLocation.toString());
		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		ArtifactRepository artifacts = mock(ArtifactRepository.class);
		TestExecutionRepository tests = mock(TestExecutionRepository.class);
		SecurityFindingRepository findings = mock(SecurityFindingRepository.class);
		ReviewReportRepository reports = mock(ReviewReportRepository.class);

		when(worktrees.findById(worktreeId)).thenReturn(Optional.of(worktree));
		Artifact artifact = new Artifact(workflowId, worktreeId, "source-file",
				"config.txt", "0".repeat(64), "CREATE");
		when(artifacts.findByWorkflowIdOrderByCreatedAtAsc(workflowId))
				.thenReturn(List.of(artifact));
		when(tests.findByWorkflowIdOrderByStartedAtAsc(workflowId))
				.thenReturn(List.of());
		when(findings.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(reports.save(any(ReviewReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

		QualityAgentService service = new QualityAgentService(worktrees, artifacts, tests,
				findings, reports);
		QualityAgentService.QualityReview review = service.review(workflowId, worktreeId);

		assertEquals("REJECT", review.report().getRecommendation());
		assertTrue(review.findings().stream().anyMatch(finding -> "CRITICAL".equals(finding.getSeverity())));
		assertTrue(review.findings().stream().anyMatch(finding -> "HIGH".equals(finding.getSeverity())));
	}

	@Test
	void failedTestEvidenceProducesReworkWithoutCriticalFindings() throws Exception {
		UUID workflowId = UUID.randomUUID();
		UUID worktreeId = UUID.randomUUID();
		Path worktreeLocation = temp.resolve("clean-worktree");
		Files.createDirectories(worktreeLocation);
		Files.writeString(worktreeLocation.resolve("Safe.java"), "class Safe {}\n",
				StandardCharsets.UTF_8);

		ExecutionWorktree worktree = new ExecutionWorktree(workflowId, UUID.randomUUID(),
				"agent/test", worktreeLocation.toString());
		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		ArtifactRepository artifacts = mock(ArtifactRepository.class);
		TestExecutionRepository tests = mock(TestExecutionRepository.class);
		SecurityFindingRepository findings = mock(SecurityFindingRepository.class);
		ReviewReportRepository reports = mock(ReviewReportRepository.class);

		when(worktrees.findById(worktreeId)).thenReturn(Optional.of(worktree));
		when(artifacts.findByWorkflowIdOrderByCreatedAtAsc(workflowId))
				.thenReturn(List.of(new Artifact(workflowId, worktreeId, "source-file",
						"Safe.java", "0".repeat(64), "CREATE")));
		TestExecution failed = new TestExecution(workflowId, worktreeId, "npm test");
		failed.complete(1, "Assertion failed");
		when(tests.findByWorkflowIdOrderByStartedAtAsc(workflowId)).thenReturn(List.of(failed));
		when(findings.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(reports.save(any(ReviewReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

		QualityAgentService service = new QualityAgentService(worktrees, artifacts, tests,
				findings, reports);
		QualityAgentService.QualityReview review = service.review(workflowId, worktreeId);

		assertEquals("REWORK", review.report().getRecommendation());
		assertTrue(review.findings().isEmpty());
	}
}
