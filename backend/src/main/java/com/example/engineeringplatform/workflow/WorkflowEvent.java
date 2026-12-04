package com.example.engineeringplatform.workflow;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "workflow_events")
public class WorkflowEvent {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "event_type", nullable = false, length = 64)
	private String eventType;

	@Column(nullable = false, length = 64)
	private String actor;

	@Column(columnDefinition = "text")
	private String details;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected WorkflowEvent() {
	}

	public WorkflowEvent(UUID workflowId, String eventType, String actor, String details) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.eventType = eventType;
		this.actor = actor;
		this.details = details;
		this.createdAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public String getEventType() { return eventType; }
	public String getActor() { return actor; }
	public String getDetails() { return details; }
	public Instant getCreatedAt() { return createdAt; }
}
