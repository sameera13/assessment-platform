package com.example.engineeringplatform.testing;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestingAgentController {

	private final TestingAgentService service;

	public TestingAgentController(TestingAgentService service) {
		this.service = service;
	}

	@PostMapping("/api/worktrees/{worktreeId}/tests")
	TestExecutionResponse execute(@PathVariable UUID worktreeId,
			@Valid @RequestBody TestRequest request) {
		return TestExecutionResponse.from(service.execute(worktreeId, request.command()));
	}

	@GetMapping("/api/workflows/{workflowId}/test-results")
	List<TestExecutionResponse> forWorkflow(@PathVariable UUID workflowId) {
		return service.forWorkflow(workflowId).stream().map(TestExecutionResponse::from).toList();
	}

	record TestRequest(@NotBlank String command) {
	}

	record TestExecutionResponse(UUID id, UUID workflowId, UUID worktreeId, String commandText,
			String status, Integer exitCode, String outputSummary, Instant startedAt,
			Instant completedAt) {
		static TestExecutionResponse from(TestExecution execution) {
			return new TestExecutionResponse(execution.getId(), execution.getWorkflowId(),
					execution.getWorktreeId(), execution.getCommandText(), execution.getStatus(),
					execution.getExitCode(), execution.getOutputSummary(), execution.getStartedAt(),
					execution.getCompletedAt());
		}
	}
}
