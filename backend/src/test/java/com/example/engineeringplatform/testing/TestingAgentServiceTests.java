package com.example.engineeringplatform.testing;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TestingAgentServiceTests {

	@TempDir
	Path temp;

	@Test
	void rejectsShellSyntaxAndAllowsRealAllowlistedCommand() throws Exception {
		Path worktreeLocation = temp.resolve("worktree");
		Files.createDirectories(worktreeLocation);
		ExecutionWorktree worktree = new ExecutionWorktree(UUID.randomUUID(), UUID.randomUUID(),
				"agent/test", worktreeLocation.toString());
		UUID worktreeId = worktree.getId();

		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		TestExecutionRepository executions = mock(TestExecutionRepository.class);
		when(worktrees.findById(worktreeId)).thenReturn(Optional.of(worktree));
		when(executions.save(any(TestExecution.class))).thenAnswer(invocation -> invocation.getArgument(0));
		TestingAgentService service = new TestingAgentService(worktrees, executions);

		ResponseStatusException shell = assertThrows(ResponseStatusException.class,
				() -> service.execute(worktreeId, "npm test; rm -rf ."));
		assertEquals(400, shell.getStatusCode().value());

		ResponseStatusException unknown = assertThrows(ResponseStatusException.class,
				() -> service.execute(worktreeId, "curl https://example.com"));
		assertEquals(400, unknown.getStatusCode().value());

		TestExecution result = service.execute(worktreeId, "npm run build");
		assertTrue(result.getStatus().equals("PASSED") || result.getStatus().equals("FAILED"));
		assertTrue(result.getOutputSummary() != null);
		assertTrue(result.getCompletedAt() != null);
	}
}
