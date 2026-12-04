package com.example.engineeringplatform.testing;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "test_results")
public class TestExecution {

	@Id
	private UUID id;

	@Column(name = "workflow_id", nullable = false, updatable = false)
	private UUID workflowId;

	@Column(name = "worktree_id", nullable = false, updatable = false)
	private UUID worktreeId;

	@Column(name = "command_text", nullable = false, length = 2000)
	private String commandText;

	@Column(nullable = false, length = 32)
	private String status;

	@Column(name = "exit_code")
	private Integer exitCode;

	@Column(name = "output_summary", columnDefinition = "text")
	private String outputSummary;

	@Column(name = "started_at", nullable = false, updatable = false)
	private Instant startedAt;

	@Column(name = "completed_at")
	private Instant completedAt;

	protected TestExecution() {
	}

	public TestExecution(UUID workflowId, UUID worktreeId, String commandText) {
		this.id = UUID.randomUUID();
		this.workflowId = workflowId;
		this.worktreeId = worktreeId;
		this.commandText = commandText;
		this.status = "RUNNING";
		this.startedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public UUID getWorkflowId() { return workflowId; }
	public UUID getWorktreeId() { return worktreeId; }
	public String getCommandText() { return commandText; }
	public String getStatus() { return status; }
	public Integer getExitCode() { return exitCode; }
	public String getOutputSummary() { return outputSummary; }
	public Instant getStartedAt() { return startedAt; }
	public Instant getCompletedAt() { return completedAt; }

	public void complete(int exitCode, String outputSummary) {
		this.exitCode = exitCode;
		this.status = exitCode == 0 ? "PASSED" : "FAILED";
		this.outputSummary = outputSummary;
		this.completedAt = Instant.now();
	}

	public void timeout(String outputSummary) {
		this.status = "TIMEOUT";
		this.outputSummary = outputSummary;
		this.completedAt = Instant.now();
	}
}
