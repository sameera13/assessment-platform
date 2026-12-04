package com.example.engineeringplatform.workflow;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

	private final WorkflowService service;

	public WorkflowController(WorkflowService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<WorkflowResponse> start(@RequestBody StartWorkflowRequest request) {
		return ResponseEntity.ok(WorkflowResponse.from(service.start(request.requirementId())));
	}

	@GetMapping("/{id}")
	WorkflowResponse get(@PathVariable UUID id) {
		return WorkflowResponse.from(service.get(id));
	}

	@PostMapping("/{id}/stop")
	WorkflowResponse stop(@PathVariable UUID id) {
		return WorkflowResponse.from(service.stop(id));
	}

	@PostMapping("/{id}/resume")
	WorkflowResponse resume(@PathVariable UUID id) {
		return WorkflowResponse.from(service.resume(id));
	}

	@PostMapping("/{id}/tasks/complete")
	WorkflowResponse completeTask(@PathVariable UUID id, @RequestBody CompleteTaskRequest request) {
		return WorkflowResponse.from(service.completeTask(id, request.taskId()));
	}

	@GetMapping("/{id}/events")
	List<EventResponse> events(@PathVariable UUID id) {
		return service.events(id).stream().map(EventResponse::from).toList();
	}

	record StartWorkflowRequest(UUID requirementId) {
	}

	record CompleteTaskRequest(UUID taskId) {
	}

	record WorkflowResponse(UUID id, UUID requirementId, UUID requirementVersionId, String status,
			String currentStage, int retryCount, Instant createdAt, Instant updatedAt) {
		static WorkflowResponse from(Workflow workflow) {
			return new WorkflowResponse(workflow.getId(), workflow.getRequirementId(),
					workflow.getRequirementVersionId(), workflow.getStatus(), workflow.getCurrentStage(),
					workflow.getRetryCount(), workflow.getCreatedAt(), workflow.getUpdatedAt());
		}
	}

	record EventResponse(UUID id, String eventType, String actor, String details, Instant createdAt) {
		static EventResponse from(WorkflowEvent event) {
			return new EventResponse(event.getId(), event.getEventType(), event.getActor(),
					event.getDetails(), event.getCreatedAt());
		}
	}
}
