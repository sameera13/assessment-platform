package com.example.engineeringplatform.governance;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApprovalController {

	private final ApprovalService service;

	public ApprovalController(ApprovalService service) {
		this.service = service;
	}

	@PostMapping("/workflows/{workflowId}/approvals")
	ResponseEntity<ApprovalResponse> request(@PathVariable UUID workflowId,
			@Valid @RequestBody ApprovalRequest request) {
		return ResponseEntity.ok(ApprovalResponse.from(service.request(workflowId, request.action(),
				request.requester(), request.evidenceRefs())));
	}

	@GetMapping("/workflows/{workflowId}/approvals")
	List<ApprovalResponse> forWorkflow(@PathVariable UUID workflowId) {
		return service.forWorkflow(workflowId).stream().map(ApprovalResponse::from).toList();
	}

	@GetMapping("/approvals")
	List<ApprovalResponse> pending() {
		return service.pending().stream().map(ApprovalResponse::from).toList();
	}

	@GetMapping("/approvals/{id}")
	ApprovalResponse get(@PathVariable UUID id) {
		return ApprovalResponse.from(service.get(id));
	}

	@PostMapping("/approvals/{id}/approve")
	ApprovalResponse approve(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) {
		return ApprovalResponse.from(service.approve(id, request.approver(), request.comments()));
	}

	@PostMapping("/approvals/{id}/reject")
	ApprovalResponse reject(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request) {
		return ApprovalResponse.from(service.reject(id, request.approver(), request.comments()));
	}

	record ApprovalRequest(@NotBlank @Size(max = 255) String action,
			@Size(max = 200) String requester,
			@Size(max = 5000) String evidenceRefs) {
	}

	record DecisionRequest(@NotBlank @Size(max = 200) String approver,
			@Size(max = 2000) String comments) {
	}

	record ApprovalResponse(UUID id, UUID workflowId, String action, String status, String requester,
			String approver, String comments, String evidenceRefs, Instant requestedAt, Instant decidedAt) {
		static ApprovalResponse from(Approval approval) {
			return new ApprovalResponse(approval.getId(), approval.getWorkflowId(), approval.getAction(),
					approval.getStatus(), approval.getRequester(), approval.getApprover(), approval.getComments(),
					approval.getEvidenceRefs(), approval.getRequestedAt(), approval.getDecidedAt());
		}
	}
}
