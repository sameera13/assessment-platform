package com.example.engineeringplatform.coding;

import java.nio.charset.StandardCharsets;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CodingAgentServiceTests {

	@TempDir
	Path temp;

	@Test
	void createsFileRecordsShaAndRejectsEscapeAndGitWrites() throws Exception {
		UUID workflowId = UUID.randomUUID();
		UUID worktreeId = UUID.randomUUID();
		ExecutionWorktree worktree = new ExecutionWorktree(workflowId, UUID.randomUUID(),
				"agent/test", temp.resolve("worktree").toString());
		Files.createDirectories(temp.resolve("worktree"));

		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		ArtifactRepository artifacts = mock(ArtifactRepository.class);
		when(worktrees.findById(worktreeId)).thenReturn(Optional.of(worktree));
		when(artifacts.save(any(Artifact.class))).thenAnswer(invocation -> invocation.getArgument(0));
		CodingAgentService service = new CodingAgentService(worktrees, artifacts);

		Artifact artifact = service.writeTextFile(worktreeId, "src/Feature.txt", "hello\n");
		assertEquals("CREATE", artifact.getOperation());
		assertEquals("src/Feature.txt", artifact.getRelativePath());
		assertEquals(64, artifact.getSha256().length());
		assertEquals("hello\n",
				Files.readString(temp.resolve("worktree/src/Feature.txt"), StandardCharsets.UTF_8));

		Artifact updated = service.writeTextFile(worktreeId, "src/Feature.txt", "updated\n");
		assertEquals("UPDATE", updated.getOperation());

		ResponseStatusException traversal = assertThrows(ResponseStatusException.class,
				() -> service.writeTextFile(worktreeId, "../escape.txt", "bad"));
		assertEquals(400, traversal.getStatusCode().value());

		ResponseStatusException gitWrite = assertThrows(ResponseStatusException.class,
				() -> service.writeTextFile(worktreeId, ".git/config", "bad"));
		assertEquals(400, gitWrite.getStatusCode().value());
		assertNotNull(updated.getCreatedAt());
		assertTrue(updated.getSha256().matches("[0-9a-f]{64}"));
	}
}
