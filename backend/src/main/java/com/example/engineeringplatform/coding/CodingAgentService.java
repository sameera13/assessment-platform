package com.example.engineeringplatform.coding;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import com.example.engineeringplatform.execution.ExecutionWorktree;
import com.example.engineeringplatform.execution.ExecutionWorktreeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CodingAgentService {

	private static final int MAX_FILE_BYTES = 1_000_000;

	private final ExecutionWorktreeRepository worktrees;
	private final ArtifactRepository artifacts;

	public CodingAgentService(ExecutionWorktreeRepository worktrees, ArtifactRepository artifacts) {
		this.worktrees = worktrees;
		this.artifacts = artifacts;
	}

	@Transactional
	public Artifact writeTextFile(UUID worktreeId, String relativePath, String content) {
		ExecutionWorktree worktree = worktrees.findById(worktreeId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Worktree not found"));
		if (!"ACTIVE".equals(worktree.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Worktree is not active");
		}
		if (relativePath == null || relativePath.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Relative path is required");
		}
		if (relativePath.length() > 2048) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Relative path is too long");
		}
		if (content == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File content is required");
		}

		byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
		if (bytes.length > MAX_FILE_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"File exceeds the 1 MB coding-agent limit");
		}

		Path root = Path.of(worktree.getWorktreeLocation()).toAbsolutePath().normalize();
		Path target;
		try {
			target = root.resolve(relativePath.replace('\\', '/')).normalize();
		} catch (RuntimeException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid relative path");
		}
		if (!target.startsWith(root)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Relative path must stay inside the worktree");
		}
		String relative = root.relativize(target).toString().replace('\\', '/');
		if (relative.startsWith(".git/") || relative.equals(".git") || relative.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Git metadata cannot be modified");
		}
		if (Files.isSymbolicLink(target)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Symbolic-link targets are not writable");
		}

		String operation = Files.exists(target) ? "UPDATE" : "CREATE";
		try {
			if (target.getParent() != null) {
				Files.createDirectories(target.getParent());
			}
			Files.write(target, bytes);
		} catch (Exception exception) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Could not write worktree file");
		}

		String sha256;
		try {
			sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
		} catch (Exception exception) {
			throw new IllegalStateException("SHA-256 is unavailable", exception);
		}
		return artifacts.save(new Artifact(worktree.getWorkflowId(), worktreeId,
				"source-file", relative, sha256, operation));
	}

	public java.util.List<Artifact> forWorkflow(UUID workflowId) {
		return artifacts.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}

	public Artifact writeDocumentation(UUID worktreeId, String fileName, String markdown) {
		if (!fileName.matches("docs/[A-Za-z0-9][A-Za-z0-9._/-]*\\.md")) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Documentation paths must be inside docs/ and end in .md");
		}
		Artifact artifact = writeTextFile(worktreeId, fileName, markdown);
		Artifact documentation = new Artifact(artifact.getWorkflowId(), artifact.getWorktreeId(),
				"documentation", artifact.getRelativePath(), artifact.getSha256(),
				artifact.getOperation());
		return artifacts.save(documentation);
	}
}
