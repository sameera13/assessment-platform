package com.example.engineeringplatform.governance;

import java.util.List;
import java.util.UUID;

import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEvent;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApprovalService {

	private final ApprovalRepository approvals;
	private final WorkflowRepository workflows;
	private final WorkflowEventRepository events;

	public ApprovalService(ApprovalRepository approvals, WorkflowRepository workflows,
			WorkflowEventRepository events) {
		this.approvals = approvals;
		this.workflows = workflows;
		this.events = events;
	}

	@Transactional
	public Approval request(UUID workflowId, String action, String requester, String evidenceRefs) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		approvalExists(workflowId, action);

		Approval approval = approvals.save(new Approval(workflowId, action, requester, evidenceRefs));
		workflow.setStatus("WAITING_APPROVAL");
		workflow.setCurrentStage("HUMAN_APPROVAL");
		events.save(new WorkflowEvent(workflowId, "APPROVAL_REQUESTED", "governance",
				"Approval requested: " + action));
		return approval;
	}

	@Transactional
	public Approval approve(UUID approvalId, String approver, String comments) {
		return decide(approvalId, "APPROVED", approver, comments);
	}

	@Transactional
	public Approval reject(UUID approvalId, String approver, String comments) {
		return decide(approvalId, "REJECTED", approver, comments);
	}

	private Approval decide(UUID approvalId, String decision, String approver, String comments) {
		Approval approval = approvals.findById(approvalId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval not found"));
		if (!"PENDING".equals(approval.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Approval has already been decided");
		}
		if (approver == null || approver.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Approver is required");
		}

		approval.decide(decision, approver.trim(), comments == null ? null : comments.trim());
		Workflow workflow = workflows.findById(approval.getWorkflowId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Workflow not found"));
		if ("APPROVED".equals(decision)) {
			workflow.setStatus("APPROVED");
			workflow.setCurrentStage("RELEASE_READINESS");
			events.save(new WorkflowEvent(workflow.getId(), "APPROVAL_GRANTED", approver,
					"Approved: " + approval.getAction()));
		} else {
			workflow.setStatus("REWORK");
			workflow.setCurrentStage("CONTROLLED_REWORK");
			events.save(new WorkflowEvent(workflow.getId(), "APPROVAL_REJECTED", approver,
					"Rejected: " + approval.getAction()));
		}
		return approval;
	}

	private void approvalExists(UUID workflowId, String action) {
		boolean duplicate = approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId).stream()
				.anyMatch(approval -> "PENDING".equals(approval.getStatus())
						&& approval.getAction().equals(action));
		if (duplicate) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"A pending approval already exists for this action");
		}
	}

	public Approval get(UUID approvalId) {
		return approvals.findById(approvalId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval not found"));
	}

	public List<Approval> forWorkflow(UUID workflowId) {
		if (!workflows.existsById(workflowId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found");
		}
		return approvals.findByWorkflowIdOrderByRequestedAtAsc(workflowId);
	}

	public List<Approval> pending() {
		return approvals.findByStatusOrderByRequestedAtAsc("PENDING");
	}
}
