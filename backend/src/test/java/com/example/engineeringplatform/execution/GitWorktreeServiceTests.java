package com.example.engineeringplatform.execution;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GitWorktreeServiceTests {

	@TempDir
	Path temp;

	@Test
	void createsReportsAndDiscardsARealGitWorktree() throws Exception {
		Path repository = temp.resolve("repository");
		Files.createDirectories(repository);
		run(repository, "git", "init", "-b", "main");
		run(repository, "git", "config", "user.email", "test@example.com");
		run(repository, "git", "config", "user.name", "Test");
		Files.writeString(repository.resolve("README.md"), "initial\n", StandardCharsets.UTF_8);
		run(repository, "git", "add", "README.md");
		run(repository, "git", "commit", "-m", "Initial");

		UUID workflowId = UUID.randomUUID();
		UUID projectId = UUID.randomUUID();
		UUID requirementId = UUID.randomUUID();
		Project project = new Project("Demo", repository.toString(), "main");
		projectId = project.getId();
		Workflow workflow = new Workflow(requirementId, UUID.randomUUID());

		ProjectRepository projects = mock(ProjectRepository.class);
		WorkflowRepository workflows = mock(WorkflowRepository.class);
		ExecutionWorktreeRepository worktrees = mock(ExecutionWorktreeRepository.class);
		when(projects.findById(projectId)).thenReturn(Optional.of(project));
		when(workflows.findById(workflowId)).thenReturn(Optional.of(workflow));
		when(worktrees.save(org.mockito.ArgumentMatchers.any(ExecutionWorktree.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		GitWorktreeService service = new GitWorktreeService(projects, workflows, worktrees,
				temp.resolve("execution").toString());
		ExecutionWorktree worktree = service.create(workflowId, projectId);

		assertEquals("ACTIVE", worktree.getStatus());
		assertTrue(worktree.getBranchName().startsWith("agent/"));
		assertTrue(Files.isDirectory(Path.of(worktree.getWorktreeLocation())));

		Files.writeString(Path.of(worktree.getWorktreeLocation()).resolve("CHANGE.md"), "changed\n",
				StandardCharsets.UTF_8);
		when(worktrees.findById(worktree.getId())).thenReturn(Optional.of(worktree));
		GitWorktreeService.WorktreeStatus status = service.status(worktree.getId());
		assertTrue(status.changedFiles().contains("CHANGE.md"));

		when(worktrees.findById(worktree.getId())).thenReturn(Optional.of(worktree));
		ExecutionWorktree discarded = service.discard(worktree.getId());
		assertEquals("DISCARDED", discarded.getStatus());
		assertFalse(Files.exists(Path.of(worktree.getWorktreeLocation())));
	}

	private void run(Path directory, String... command) throws Exception {
		Process process = new ProcessBuilder(command).directory(directory.toFile())
				.redirectErrorStream(true).start();
		assertEquals(0, process.waitFor(), new String(process.getInputStream().readAllBytes(),
				StandardCharsets.UTF_8));
	}
}
