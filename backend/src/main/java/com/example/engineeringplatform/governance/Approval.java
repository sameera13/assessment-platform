package com.example.engineeringplatform.governance;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "approvals")
public class Approval {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(nullable = false, length = 255)
	private String action;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(length = 200)
	private String requester;

	@Column(length = 200)
	private String approver;

	@Column(length = 2000)
	private String comments;

	@Column(name = "evidence_refs", columnDefinition = "text")
	private String evidenceRefs;

	@Column(name = "requested_at", nullable = false, updatable = false)
	private Instant requestedAt;

	@Column(name = "decided_at")
	private Instant decidedAt;

	protected Approval() {
	}

	public Approval(UUID workflowId, String action, String requester, String evidenceRefs) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.action = action;
		this.requester = requester;
		this.evidenceRefs = evidenceRefs;
		this.status = "PENDING";
		this.requestedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public String getAction() { return action; }
	public String getStatus() { return status; }
	public String getRequester() { return requester; }
	public String getApprover() { return approver; }
	public String getComments() { return comments; }
	public String getEvidenceRefs() { return evidenceRefs; }
	public Instant getRequestedAt() { return requestedAt; }
	public Instant getDecidedAt() { return decidedAt; }

	public void decide(String status, String approver, String comments) {
		this.status = status;
		this.approver = approver;
		this.comments = comments;
		this.decidedAt = Instant.now();
	}
}
