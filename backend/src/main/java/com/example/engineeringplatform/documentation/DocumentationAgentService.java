package com.example.engineeringplatform.documentation;

import java.util.UUID;
import java.util.Map;

import com.example.engineeringplatform.coding.Artifact;
import com.example.engineeringplatform.coding.CodingAgentService;
import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import com.example.engineeringplatform.reporting.EngineeringReportService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentationAgentService {

	private final ExecutionWorktreeRepository worktrees;
	private final CodingAgentService coding;
	private final EngineeringReportService reports;

	public DocumentationAgentService(ExecutionWorktreeRepository worktrees,
			CodingAgentService coding, EngineeringReportService reports) {
		this.worktrees = worktrees;
		this.coding = coding;
		this.reports = reports;
	}

	public Artifact generateEngineeringSummary(UUID workflowId, UUID worktreeId) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		if (!worktree.getWorkflowId().equals(workflowId)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Worktree belongs to another workflow");
		}
		EngineeringReportService.EngineeringReport report = reports.report(workflowId);
		Object workflowObject = report.sections().get("workflow");
		Object requirementObject = report.sections().get("requirement");
		String workflowStatus = "UNKNOWN";
		String requirementText = "Not available";
		if (workflowObject instanceof Map<?, ?> workflowMap) {
			workflowStatus = String.valueOf(workflowMap.get("status"));
		}
		if (requirementObject instanceof Map<?, ?> requirementMap) {
			Object text = requirementMap.get("originalText");
			if (text != null) requirementText = text.toString();
		}

		String markdown = """
				# Engineering Summary

				- Workflow ID: %s
				- Generated: %s
				- Workflow status: %s

				## Requirement

				%s

				## Architecture

				See the persisted architecture report in the engineering platform.

				## Execution Evidence

				- Tasks: %d
				- Artifacts: %d
				- Test results: %d
				- Security findings: %d
				- Approval records: %d

				## Risks and Limitations

				- Live repository changes require human approval.
				- Deterministic security findings do not replace professional security review.
				- Tests apply only to the reported worktree and command.
				- No production deployment is performed automatically.
				""".formatted(
						report.workflowId(),
						report.generatedAt(),
						workflowStatus,
						requirementText,
						codingCount(report.sections().get("tasks")),
						codingCount(report.sections().get("artifacts")),
						codingCount(report.sections().get("testResults")),
						codingCount(report.sections().get("securityFindings")),
						codingCount(report.sections().get("approvals")));

		return coding.writeDocumentation(worktreeId, "docs/engineering-summary.md", markdown);
	}

	private int codingCount(Object value) {
		if (value instanceof java.util.List<?> list) return list.size();
		return 0;
	}
}
