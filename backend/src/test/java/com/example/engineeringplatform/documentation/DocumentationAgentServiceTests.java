package com.example.engineeringplatform.documentation;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.coding.Artifact;
import com.example.engineeringplatform.coding.CodingAgentService;
import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import com.example.engineeringplatform.reporting.EngineeringReportService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentationAgentServiceTests {

	@Test
	void generatesEngineeringSummaryArtifact() {
		UUID workflowId = UUID.randomUUID();
		UUID worktreeId = UUID.randomUUID();
		ExecutionWorktree worktree = new ExecutionWorktree(workflowId, UUID.randomUUID(),
				"agent/test", "D:\\temp\\worktree");

		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		CodingAgentService coding = mock(CodingAgentService.class);
		EngineeringReportService reports = mock(EngineeringReportService.class);

		when(worktrees.findById(worktreeId)).thenReturn(Optional.of(worktree));
		Map<String, Object> sections = new LinkedHashMap<>();
		sections.put("workflow", Map.of("status", "APPROVED"));
		sections.put("requirement", Map.of("originalText", "Build a URL shortener"));
		sections.put("tasks", List.of("T1", "T2"));
		sections.put("artifacts", List.of("a"));
		sections.put("testResults", List.of("t"));
		sections.put("securityFindings", List.of("s"));
		sections.put("approvals", List.of("p"));
		EngineeringReportService.EngineeringReport report =
				new EngineeringReportService.EngineeringReport(workflowId, Instant.now(), sections);
		when(reports.report(workflowId)).thenReturn(report);
		when(coding.writeDocumentation(eq(worktreeId), eq("docs/engineering-summary.md"), anyString()))
				.thenAnswer(invocation -> new Artifact(workflowId, worktreeId, "documentation",
						invocation.getArgument(1), "0".repeat(64), "CREATE"));

		DocumentationAgentService service =
				new DocumentationAgentService(worktrees, coding, reports);
		Artifact artifact = service.generateEngineeringSummary(workflowId, worktreeId);

		assertEquals("docs/engineering-summary.md", artifact.getRelativePath());
		assertEquals("documentation", artifact.getArtifactType());
		verify(coding).writeDocumentation(eq(worktreeId), eq("docs/engineering-summary.md"), anyString());
	}
}
