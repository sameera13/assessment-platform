package com.example.engineeringplatform.reporting;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.governance.ApprovalRepository;
import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.recovery.TaskFailureRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MetricsServiceTests {

	@Test
	void calculatesPersistedTaskAndWorkflowMetrics() {
		UUID workflowId = UUID.randomUUID();
		UUID requirementId = UUID.randomUUID();
		UUID versionId = UUID.randomUUID();
		Workflow workflow = new Workflow(requirementId, versionId);
		workflow.setStatus("COMPLETED");
		EngineeringTask completed = new EngineeringTask(requirementId, versionId,
				"T1", "Completed", "Done", "agent", "HIGH", "Output", "Pass", false);
		completed.setStatus("COMPLETED");
		completed.incrementRetry();
		EngineeringTask blocked = new EngineeringTask(requirementId, versionId,
				"T2", "Blocked", "Blocked", "agent", "HIGH", "Output", "Pass", false);
		blocked.setStatus("BLOCKED");

		WorkflowRepository workflows = mock(WorkflowRepository.class);
		EngineeringTaskRepository tasks = mock(EngineeringTaskRepository.class);
		ApprovalRepository approvals = mock(ApprovalRepository.class);
		TaskFailureRepository failures = mock(TaskFailureRepository.class);
		when(workflows.findById(workflowId)).thenReturn(Optional.of(workflow));
		when(tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId))
				.thenReturn(List.of(completed, blocked));
		when(approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId)).thenReturn(List.of());
		when(failures.findByWorkflowIdOrderByCreatedAtAsc(workflowId)).thenReturn(List.of());

		MetricsService service = new MetricsService(workflows, tasks, approvals, failures);
		MetricsService.MetricsSnapshot snapshot = service.metrics(workflowId);

		assertEquals("COMPLETED", snapshot.workflowStatus());
		assertEquals(true, snapshot.metrics().get("workflowSuccess"));
		assertEquals(100.0, snapshot.metrics().get("workflowSuccessRate"));
		assertEquals(33.33, snapshot.metrics().get("taskSuccessRatePercent"));
		assertEquals(1L, snapshot.metrics().get("retryCount"));
		assertTrue(snapshot.metrics().containsKey("mttrDefinition"));
	}
}
