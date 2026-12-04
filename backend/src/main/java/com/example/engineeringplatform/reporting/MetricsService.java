package com.example.engineeringplatform.reporting;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.LinkedHashMap;

import com.example.engineeringplatform.governance.Approval;
import com.example.engineeringplatform.governance.ApprovalRepository;
import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.recovery.TaskFailureRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.stereotype.Service;

@Service
public class MetricsService {

	private final WorkflowRepository workflows;
	private final EngineeringTaskRepository tasks;
	private final ApprovalRepository approvals;
	private final TaskFailureRepository failures;

	public MetricsService(WorkflowRepository workflows, EngineeringTaskRepository tasks,
			ApprovalRepository approvals, TaskFailureRepository failures) {
		this.workflows = workflows;
		this.tasks = tasks;
		this.approvals = approvals;
		this.failures = failures;
	}

	public MetricsSnapshot metrics(UUID workflowId) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
						org.springframework.http.HttpStatus.NOT_FOUND, "Workflow not found"));
		List<EngineeringTask> workflowTasks = tasks.findByRequirementIdOrderByTaskKeyAsc(
				workflow.getRequirementId());
		long completedTasks = workflowTasks.stream().filter(task -> "COMPLETED".equals(task.getStatus())).count();
		long failedTasks = workflowTasks.stream().filter(task ->
				List.of("FAILED", "BLOCKED", "STALE").contains(task.getStatus())).count();
		long taskAttempts = workflowTasks.stream().mapToLong(task -> 1L + task.getRetryCount()).sum();
		double taskSuccessRate = taskAttempts == 0 ? 0.0 :
				(completedTasks * 100.0) / taskAttempts;

		boolean terminalSuccess = List.of("COMPLETED", "APPROVED").contains(workflow.getStatus());
		long approvalWaitSeconds = approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId).stream()
				.filter(approval -> approval.getDecidedAt() != null)
				.mapToLong(approval -> Duration.between(approval.getRequestedAt(),
						approval.getDecidedAt()).getSeconds())
				.sum();
		int approvalCount = approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId).size();
		long avgApprovalWait = approvalCount == 0 ? 0 :
				approvalWaitSeconds / approvalCount;
		long retryCount = workflowTasks.stream().mapToLong(EngineeringTask::getRetryCount).sum();
		long failureCount = failures.findByWorkflowIdOrderByCreatedAtAsc(workflowId).size();
		Instant end = terminalSuccess ? workflow.getUpdatedAt() : null;
		long latencySeconds = end == null ? 0 :
				Duration.between(workflow.getCreatedAt(), end).getSeconds();

		LinkedHashMap<String, Object> values = new LinkedHashMap<>();
		values.put("workflowSuccess", terminalSuccess);
		values.put("workflowSuccessRate", terminalSuccess ? 100.0 : 0.0);
		values.put("taskSuccessRatePercent", round(taskSuccessRate));
		values.put("completedTasks", completedTasks);
		values.put("failedOrStaleTasks", failedTasks);
		values.put("retryCount", retryCount);
		values.put("failureCount", failureCount);
		values.put("averageApprovalWaitSeconds", avgApprovalWait);
		values.put("endToEndLatencySeconds", latencySeconds);
		values.put("mttrSeconds", null);
		values.put("mttrDefinition",
				"Failure start to successful task recovery; null until recovery evidence is persisted.");
		values.put("definitions", Map.of(
				"taskSuccessRate", "Completed tasks divided by completed task attempts",
				"workflowSuccess", "Workflow is terminally completed or approved",
				"endToEndLatency", "Workflow created_at to final success timestamp"));
		return new MetricsSnapshot(workflowId, workflow.getStatus(), values);
	}

	private double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	public record MetricsSnapshot(UUID workflowId, String workflowStatus, Map<String, Object> metrics) {
	}
}
