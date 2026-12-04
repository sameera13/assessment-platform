package com.example.engineeringplatform.replanning;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReplanningController {

	private final ReplanningService service;

	public ReplanningController(ReplanningService service) {
		this.service = service;
	}

	@PostMapping("/api/workflows/{workflowId}/replan")
	ReplanResponse replan(@PathVariable UUID workflowId, @Valid @RequestBody ReplanRequest request) {
		ReplanningService.ReplanResult result = service.replan(workflowId, request.expectedVersion(),
				request.revisedText(), request.reason());
		return ReplanResponse.from(result);
	}

	@GetMapping("/api/workflows/{workflowId}/replans")
	List<ReplanHistoryResponse> history(@PathVariable UUID workflowId) {
		return service.history(workflowId).stream().map(ReplanHistoryResponse::from).toList();
	}

	record ReplanRequest(@Min(1) int expectedVersion,
			@NotBlank @Size(max = 10000) String revisedText,
			@NotBlank @Size(max = 2000) String reason) {
	}

	record ReplanResponse(UUID id, UUID workflowId, UUID fromVersionId, UUID toVersionId,
			String reason, String staleTaskIds, String preservedTaskIds, Instant createdAt,
			List<?> revisedPlan) {
		static ReplanResponse from(ReplanningService.ReplanResult result) {
			Replan replan = result.replan();
			return new ReplanResponse(replan.getId(), replan.getWorkflowId(), replan.getFromVersionId(),
					replan.getToVersionId(), replan.getReason(), replan.getStaleTaskIds(),
					replan.getPreservedTaskIds(), replan.getCreatedAt(), result.revisedPlan());
		}
	}

	record ReplanHistoryResponse(UUID id, UUID workflowId, UUID fromVersionId, UUID toVersionId,
			String reason, String staleTaskIds, String preservedTaskIds, Instant createdAt) {
		static ReplanHistoryResponse from(Replan replan) {
			return new ReplanHistoryResponse(replan.getId(), replan.getWorkflowId(), replan.getFromVersionId(),
					replan.getToVersionId(), replan.getReason(), replan.getStaleTaskIds(),
					replan.getPreservedTaskIds(), replan.getCreatedAt());
		}
	}
}
