package com.example.engineeringplatform.execution;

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
@RequestMapping("/api")
public class ExecutionController {

	private final GitWorktreeService service;
	private final ExecutionWorktreeRepository worktrees;

	public ExecutionController(GitWorktreeService service, ExecutionWorktreeRepository worktrees) {
		this.service = service;
		this.worktrees = worktrees;
	}

	@PostMapping("/workflows/{workflowId}/worktrees")
	ResponseEntity<WorktreeResponse> create(@PathVariable UUID workflowId,
			@RequestBody CreateWorktreeRequest request) {
		return ResponseEntity.ok(WorktreeResponse.from(
				service.create(workflowId, request.projectId())));
	}

	@GetMapping("/workflows/{workflowId}/worktrees")
	List<WorktreeResponse> list(@PathVariable UUID workflowId) {
		return worktrees.findByWorkflowIdOrderByCreatedAtAsc(workflowId).stream()
				.map(WorktreeResponse::from).toList();
	}

	@GetMapping("/worktrees/{worktreeId}/status")
	GitWorktreeService.WorktreeStatus status(@PathVariable UUID worktreeId) {
		return service.status(worktreeId);
	}

	@PostMapping("/worktrees/{worktreeId}/discard")
	WorktreeResponse discard(@PathVariable UUID worktreeId) {
		return WorktreeResponse.from(service.discard(worktreeId));
	}

	record CreateWorktreeRequest(UUID projectId) {
	}

	record WorktreeResponse(UUID id, UUID workflowId, UUID projectId, String branchName,
			String worktreeLocation, String status, Instant createdAt, Instant updatedAt) {
		static WorktreeResponse from(ExecutionWorktree worktree) {
			return new WorktreeResponse(worktree.getId(), worktree.getWorkflowId(),
					worktree.getProjectId(), worktree.getBranchName(), worktree.getWorktreeLocation(),
					worktree.getStatus(), worktree.getCreatedAt(), worktree.getUpdatedAt());
		}
	}
}
