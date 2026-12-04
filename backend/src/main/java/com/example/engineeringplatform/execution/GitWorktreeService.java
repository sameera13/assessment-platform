package com.example.engineeringplatform.execution;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GitWorktreeService {

	private final ProjectRepository projects;
	private final WorkflowRepository workflows;
	private final ExecutionWorktreeRepository worktrees;
	private final Path executionRoot;

	public GitWorktreeService(ProjectRepository projects, WorkflowRepository workflows,
			ExecutionWorktreeRepository worktrees,
			@Value("${app.execution.root}") String executionRoot) {
		this.projects = projects;
		this.workflows = workflows;
		this.worktrees = worktrees;
		this.executionRoot = Path.of(executionRoot).toAbsolutePath().normalize();
	}

	@Transactional
	public ExecutionWorktree create(UUID workflowId, UUID projectId) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		Project project = projects.findById(projectId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
		return createInProject(workflowId, project);
	}

	private ExecutionWorktree createInProject(UUID workflowId, Project project) {
		Path repository = Path.of(project.getRepositoryLocation()).toAbsolutePath().normalize();
		if (!Files.isDirectory(repository.resolve(".git"))) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Project is not a local Git repository");
		}
		String branchName = "agent/" + workflowId.toString();
		Path location;
		try {
			Files.createDirectories(executionRoot);
			location = executionRoot.resolve(workflowId.toString()).normalize();
			if (Files.exists(location)) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"A worktree already exists for this workflow");
			}
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Execution root cannot be created");
		}

		CommandResult result = run(repository, "git", "worktree", "add", "-b", branchName,
				location.toString(), project.getDefaultBranch());
		if (!result.success()) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Git worktree creation failed: " + result.stderr());
		}
		return worktrees.save(new ExecutionWorktree(workflowId, project.getId(),
				branchName, location.toString()));
	}

	public WorktreeStatus status(UUID worktreeId) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		Project project = projects.findById(worktree.getProjectId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Project not found"));
		Path repository = Path.of(worktree.getWorktreeLocation());
		CommandResult status = run(repository, "git", "status", "--porcelain=v1");
		if (!status.success()) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Could not read worktree status");
		}
		CommandResult diff = run(repository, "git", "diff", "--stat");
		return new WorktreeStatus(worktree.getId(), worktree.getBranchName(),
				worktree.getStatus(), status.stdout().trim(), diff.stdout().trim());
	}

	@Transactional
	public ExecutionWorktree discard(UUID worktreeId) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		if (!"ACTIVE".equals(worktree.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Worktree is not active");
		}
		Project project = projects.findById(worktree.getProjectId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Project not found"));
		Path repository = Path.of(project.getRepositoryLocation()).normalize();
		CommandResult remove = run(repository, "git", "worktree", "remove", "--force",
				worktree.getWorktreeLocation());
		if (!remove.success()) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Could not discard worktree: " + remove.stderr());
		}
		run(repository, "git", "branch", "-D", worktree.getBranchName());
		worktree.setStatus("DISCARDED");
		return worktree;
	}

	private CommandResult run(Path directory, String... command) {
		try {
			ProcessBuilder builder = new ProcessBuilder(command);
			builder.directory(directory.toFile());
			builder.redirectErrorStream(false);
			Process process = builder.start();
			boolean finished = process.waitFor(2, TimeUnit.MINUTES);
			if (!finished) {
				process.destroyForcibly();
				return new CommandResult(false, "", "Command timed out");
			}
			String stdout = read(process.inputReader(StandardCharsets.UTF_8));
			String stderr = read(process.errorReader(StandardCharsets.UTF_8));
			return new CommandResult(process.exitValue() == 0, stdout, stderr);
		} catch (IOException | InterruptedException exception) {
			if (exception instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			return new CommandResult(false, "", exception.getMessage());
		}
	}

	private String read(BufferedReader reader) throws IOException {
		StringBuilder value = new StringBuilder();
		String line;
		while ((line = reader.readLine()) != null) {
			value.append(line).append('\n');
		}
		return value.toString();
	}

	public record CommandResult(boolean success, String stdout, String stderr) {
	}

	public record WorktreeStatus(UUID id, String branchName, String status,
			String changedFiles, String diffStat) {
	}
}
