package com.example.engineeringplatform.recovery;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RecoveryController {

	private final RecoveryService service;

	public RecoveryController(RecoveryService service) {
		this.service = service;
	}

	@PostMapping("/api/workflows/{workflowId}/failures")
	TaskFailureResponse fail(@PathVariable UUID workflowId,
			@Valid @RequestBody FailureRequest request) {
		return TaskFailureResponse.from(service.fail(workflowId, request.taskId(),
				request.failureClass(), request.details()));
	}

	@PostMapping("/api/failures/{failureId}/retry")
	TaskFailureResponse retry(@PathVariable UUID failureId) {
		return TaskFailureResponse.from(service.retry(failureId));
	}

	@GetMapping("/api/workflows/{workflowId}/failures")
	List<TaskFailureResponse> forWorkflow(@PathVariable UUID workflowId) {
		return service.forWorkflow(workflowId).stream().map(TaskFailureResponse::from).toList();
	}

	record FailureRequest(UUID taskId,
			@NotBlank @Size(max = 32) String failureClass,
			@Size(max = 4000) String details) {
	}

	record TaskFailureResponse(UUID id, UUID workflowId, UUID taskId, String failureClass,
			String details, String status, int retryCount, Instant createdAt, Instant resolvedAt) {
		static TaskFailureResponse from(TaskFailure failure) {
			return new TaskFailureResponse(failure.getId(), failure.getWorkflowId(), failure.getTaskId(),
					failure.getFailureClass(), failure.getDetails(), failure.getStatus(),
					failure.getRetryCount(), failure.getCreatedAt(), failure.getResolvedAt());
		}
	}
}
