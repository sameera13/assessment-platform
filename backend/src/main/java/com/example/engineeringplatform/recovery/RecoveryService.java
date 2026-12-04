package com.example.engineeringplatform.recovery;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEvent;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RecoveryService {

	private static final Set<String> RETRYABLE =
			Set.of("TRANSIENT_INFRASTRUCTURE", "INVALID_AI_OUTPUT", "COMPILATION_FAILURE", "TEST_FAILURE");

	private final TaskFailureRepository failures;
	private final EngineeringTaskRepository tasks;
	private final WorkflowRepository workflows;
	private final WorkflowEventRepository events;
	private final int maxRetries;

	public RecoveryService(TaskFailureRepository failures, EngineeringTaskRepository tasks,
			WorkflowRepository workflows, WorkflowEventRepository events,
			@Value("${app.task.max-retries:2}") int maxRetries) {
		this.failures = failures;
		this.tasks = tasks;
		this.workflows = workflows;
		this.events = events;
		this.maxRetries = Math.max(0, maxRetries);
	}

	@Transactional
	public TaskFailure fail(UUID workflowId, UUID taskId, String failureClass, String details) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		EngineeringTask task = tasks.findById(taskId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
		if (!task.getRequirementId().equals(workflow.getRequirementId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Task belongs to another requirement");
		}

		String normalizedClass = normalizeClass(failureClass);
		String status;
		if (!RETRYABLE.contains(normalizedClass)) {
			status = "SAFE_STOP";
			task.setStatus("BLOCKED");
			workflow.setStatus("SAFE_STOP");
			workflow.setCurrentStage("SAFE_STOP");
		} else if (task.getRetryCount() >= maxRetries) {
			status = "SAFE_STOP";
			task.setStatus("BLOCKED");
			workflow.setStatus("SAFE_STOP");
			workflow.setCurrentStage("SAFE_STOP");
		} else {
			status = "RETRY_PENDING";
			task.setStatus("FAILED");
		}
		TaskFailure failure = failures.save(new TaskFailure(workflowId, taskId, normalizedClass,
				details, status, task.getRetryCount()));
		events.save(new WorkflowEvent(workflowId, "TASK_FAILURE_RECORDED", "recovery",
				task.getTaskKey() + " failed: " + normalizedClass + " -> " + status));
		return failure;
	}

	@Transactional
	public TaskFailure retry(UUID failureId) {
		TaskFailure failure = failures.findById(failureId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Failure not found"));
		if (!"RETRY_PENDING".equals(failure.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Failure is not eligible for retry");
		}
		EngineeringTask task = tasks.findById(failure.getTaskId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
		if (task.getRetryCount() >= maxRetries) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Retry limit reached");
		}
		task.incrementRetry();
		task.setStatus("PENDING");
		Workflow workflow = workflows.findById(failure.getWorkflowId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		workflow.setStatus("RUNNING");
		workflow.setCurrentStage("TASK_RETRY");
		workflow.incrementRetry();
		failure.resolve("RETRY_DISPATCHED");
		events.save(new WorkflowEvent(workflow.getId(), "TASK_RETRY", "recovery",
				task.getTaskKey() + " retry " + task.getRetryCount()));
		return failure;
	}

	public List<TaskFailure> forWorkflow(UUID workflowId) {
		if (!workflows.existsById(workflowId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found");
		}
		return failures.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}

	private String normalizeClass(String failureClass) {
		String normalized = failureClass == null ? "" :
				failureClass.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
		return normalized.isBlank() ? "UNKNOWN" : normalized;
	}
}
