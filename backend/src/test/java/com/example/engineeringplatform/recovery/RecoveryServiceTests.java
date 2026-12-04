package com.example.engineeringplatform.recovery;

import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecoveryServiceTests {

	private TaskFailureRepository failures;
	private EngineeringTaskRepository tasks;
	private WorkflowRepository workflows;
	private WorkflowEventRepository events;
	private RecoveryService service;

	@BeforeEach
	void setUp() {
		failures = mock(TaskFailureRepository.class);
		tasks = mock(EngineeringTaskRepository.class);
		workflows = mock(WorkflowRepository.class);
		events = mock(WorkflowEventRepository.class);
		service = new RecoveryService(failures, tasks, workflows, events, 2);
	}

	@Test
	void transientFailureIsRetryable() {
		UUID workflowId = UUID.randomUUID();
		UUID taskId = UUID.randomUUID();
		Workflow workflow = new Workflow(UUID.randomUUID(), UUID.randomUUID());
		EngineeringTask task = new EngineeringTask(workflow.getRequirementId(), workflow.getRequirementVersionId(),
				"T1", "Test", "Test task", "testing_agent", "HIGH", "Result", "Pass", false);
		UUID taskEntityId = task.getId();

		when(workflows.findById(workflowId)).thenReturn(Optional.of(workflow));
		when(tasks.findById(taskId)).thenReturn(Optional.of(task));
		when(failures.save(any(TaskFailure.class))).thenAnswer(invocation -> invocation.getArgument(0));

		TaskFailure failure = service.fail(workflowId, taskId, "TEST_FAILURE", "Assertion failed");

		assertEquals("RETRY_PENDING", failure.getStatus());
		verify(events).save(any());
		assertEquals(taskEntityId, task.getId());
	}

	@Test
	void policyViolationSafeStops() {
		UUID workflowId = UUID.randomUUID();
		UUID taskId = UUID.randomUUID();
		Workflow workflow = new Workflow(UUID.randomUUID(), UUID.randomUUID());
		EngineeringTask task = new EngineeringTask(workflow.getRequirementId(), workflow.getRequirementVersionId(),
				"T5", "Security", "Review security", "security_agent", "HIGH", "Findings", "Safe", true);

		when(workflows.findById(workflowId)).thenReturn(Optional.of(workflow));
		when(tasks.findById(taskId)).thenReturn(Optional.of(task));
		when(failures.save(any(TaskFailure.class))).thenAnswer(invocation -> invocation.getArgument(0));

		TaskFailure failure = service.fail(workflowId, taskId, "POLICY_VIOLATION", "Secret found");

		assertEquals("SAFE_STOP", failure.getStatus());
		assertEquals("SAFE_STOP", workflow.getStatus());
		assertEquals("BLOCKED", task.getStatus());
	}
}
