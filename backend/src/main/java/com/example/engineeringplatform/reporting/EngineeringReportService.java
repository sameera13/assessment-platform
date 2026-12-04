package com.example.engineeringplatform.reporting;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.example.engineeringplatform.architecture.ArchitectureAnalysisService;
import com.example.engineeringplatform.coding.ArtifactRepository;
import com.example.engineeringplatform.governance.ApprovalRepository;
import com.example.engineeringplatform.planning.TaskPlanningService;
import com.example.engineeringplatform.quality.QualityAgentService;
import com.example.engineeringplatform.requirement.Requirement;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementAnalysisService;
import com.example.engineeringplatform.testing.TestExecutionRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EngineeringReportService {

	private final WorkflowRepository workflows;
	private final WorkflowEventRepository events;
	private final RequirementRepository requirements;
	private final RequirementAnalysisService requirementAnalysis;
	private final ArchitectureAnalysisService architecture;
	private final TaskPlanningService planning;
	private final ArtifactRepository artifacts;
	private final TestExecutionRepository tests;
	private final ApprovalRepository approvals;
	private final QualityAgentService quality;
	private final MetricsService metrics;

	public EngineeringReportService(WorkflowRepository workflows, WorkflowEventRepository events,
			RequirementRepository requirements, RequirementAnalysisService requirementAnalysis,
			ArchitectureAnalysisService architecture, TaskPlanningService planning,
			ArtifactRepository artifacts, TestExecutionRepository tests,
			ApprovalRepository approvals, QualityAgentService quality, MetricsService metrics) {
		this.workflows = workflows;
		this.events = events;
		this.requirements = requirements;
		this.requirementAnalysis = requirementAnalysis;
		this.architecture = architecture;
		this.planning = planning;
		this.artifacts = artifacts;
		this.tests = tests;
		this.approvals = approvals;
		this.quality = quality;
		this.metrics = metrics;
	}

	public EngineeringReport report(UUID workflowId) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		Requirement requirement = requirements.findById(workflow.getRequirementId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));

		Map<String, Object> sections = new LinkedHashMap<>();
		sections.put("workflow", Map.of(
				"id", workflow.getId(),
				"status", workflow.getStatus(),
				"currentStage", workflow.getCurrentStage(),
				"createdAt", workflow.getCreatedAt(),
				"updatedAt", workflow.getUpdatedAt()));
		sections.put("requirement", Map.of(
				"id", requirement.getId(),
				"originalText", requirement.getOriginalText(),
				"status", requirement.getStatus()));
		sections.put("requirementAnalysis",
				readOptionalRequirementAnalysis(workflow.getRequirementId()));
		sections.put("architecture",
				readOptionalArchitecture(workflow.getRequirementId()));
		sections.put("tasks",
				readOptionalPlan(workflow.getRequirementId()));
		sections.put("artifacts", artifacts.findByWorkflowIdOrderByCreatedAtAsc(workflowId));
		sections.put("testResults", tests.findByWorkflowIdOrderByStartedAtAsc(workflowId));
		sections.put("securityFindings", quality.findings(workflowId));
		sections.put("reviewReports", quality.reports(workflowId));
		sections.put("approvals", approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId));
		sections.put("auditEvents", events.findByWorkflowIdOrderByCreatedAtAsc(workflowId));
		sections.put("metrics", metrics.metrics(workflowId).metrics());
		sections.put("risks", List.of(
				"Live repository modifications and production merges require explicit approval.",
				"Deterministic findings do not replace qualified security review.",
				"Test evidence is valid only for the reported worktree and command."));
		sections.put("assumptions", List.of(
				"The final brownfield feature is selected before implementation.",
				"One operator manages the local prototype."));
		sections.put("limitations", List.of(
				"No autonomous production deployment is supported.",
				"Model execution remains provider-optional.",
				"Docker/Kubernetes isolation is not completed.",
				"PostgreSQL compatibility is not yet proven."));

		return new EngineeringReport(workflowId, Instant.now(), sections);
	}

	private Object readOptionalRequirementAnalysis(UUID requirementId) {
		try {
			return requirementAnalysis.find(requirementId);
		} catch (ResponseStatusException exception) {
			return Map.of("status", "NOT_AVAILABLE");
		}
	}

	private Object readOptionalArchitecture(UUID requirementId) {
		try {
			return architecture.find(requirementId);
		} catch (ResponseStatusException exception) {
			return Map.of("status", "NOT_AVAILABLE");
		}
	}

	private Object readOptionalPlan(UUID requirementId) {
		try {
			return planning.getPlan(requirementId);
		} catch (ResponseStatusException exception) {
			return List.of();
		}
	}

	public record EngineeringReport(UUID workflowId, Instant generatedAt,
			Map<String, Object> sections) {
	}
}
