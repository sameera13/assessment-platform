package com.example.engineeringplatform.testing;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TestingAgentService {

	private final ExecutionWorktreeRepository worktrees;
	private final TestExecutionRepository executions;

	public TestingAgentService(ExecutionWorktreeRepository worktrees,
			TestExecutionRepository executions) {
		this.worktrees = worktrees;
		this.executions = executions;
	}

	@Transactional
	public TestExecution execute(UUID worktreeId, String command) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		if (!"ACTIVE".equals(worktree.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Worktree is not active");
		}
		List<String> allowlisted = parseAllowlistedCommand(command);
		Path directory = Path.of(worktree.getWorktreeLocation()).toAbsolutePath().normalize();
		if (!Files.isDirectory(directory)) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Worktree directory is unavailable");
		}

		TestExecution execution = executions.save(new TestExecution(worktree.getWorkflowId(),
				worktreeId, String.join(" ", allowlisted)));
		try {
			ProcessBuilder builder = new ProcessBuilder(allowlisted);
			builder.directory(directory.toFile());
			builder.redirectErrorStream(true);
			Process process = builder.start();
			boolean finished = process.waitFor(5, TimeUnit.MINUTES);
			if (!finished) {
				process.destroyForcibly();
				execution.timeout("Command exceeded the 5-minute execution limit");
				return executions.save(execution);
			}
			String output = read(process.inputReader(StandardCharsets.UTF_8));
			execution.complete(process.exitValue(), summarize(output));
			return executions.save(execution);
		} catch (IOException | InterruptedException exception) {
			if (exception instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			execution.complete(125, "Execution failed: " + exception.getMessage());
			return executions.save(execution);
		}
	}

	private List<String> parseAllowlistedCommand(String command) {
		if (command == null || command.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Test command is required");
		}
		String normalized = command.trim();
		if (normalized.contains(";") || normalized.contains("&&") || normalized.contains("|")
				|| normalized.contains("`") || normalized.contains("$(")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Shell syntax is not allowed");
		}

		String lower = normalized.toLowerCase(Locale.ROOT);
		if (lower.equals("./mvnw test") || lower.equals(".\\mvnw.cmd test")
				|| lower.equals("mvn test") || lower.equals("mvnw test")
				|| lower.equals("npm test") || lower.equals("npm run test")
				|| lower.equals("npm run build")) {
			return switch (lower) {
				case "./mvnw test" -> List.of("./mvnw", "test");
				case ".\\mvnw.cmd test", "mvnw test" -> isWindows()
						? List.of("mvnw.cmd", "test") : List.of("./mvnw", "test");
				case "mvn test" -> List.of("mvn", "test");
				case "npm test" -> List.of("npm", "test");
				case "npm run test" -> List.of("npm", "run", "test");
				case "npm run build" -> List.of("npm", "run", "build");
				default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Test command is not allowed");
			};
		}
		throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
				"Test command is not allowlisted");
	}

	private boolean isWindows() {
		return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
	}

	private String read(BufferedReader reader) throws IOException {
		StringBuilder value = new StringBuilder();
		String line;
		int lines = 0;
		while ((line = reader.readLine()) != null && lines < 1000) {
			value.append(line).append('\n');
			lines++;
		}
		return value.toString();
	}

	private String summarize(String output) {
		if (output.length() <= 4000) return output;
		return output.substring(0, 4000);
	}

	public List<TestExecution> forWorkflow(UUID workflowId) {
		return executions.findByWorkflowIdOrderByStartedAtAsc(workflowId);
	}
}
