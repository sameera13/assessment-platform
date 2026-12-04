package com.example.engineeringplatform.coding;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CodingAgentController {

	private final CodingAgentService service;

	public CodingAgentController(CodingAgentService service) {
		this.service = service;
	}

	@PostMapping("/api/worktrees/{worktreeId}/coding/files")
	ArtifactResponse write(@PathVariable UUID worktreeId,
			@Valid @RequestBody WriteFileRequest request) {
		return ArtifactResponse.from(service.writeTextFile(worktreeId,
				request.relativePath(), request.content()));
	}

	@GetMapping("/api/workflows/{workflowId}/artifacts")
	List<ArtifactResponse> artifacts(@PathVariable UUID workflowId) {
		return service.forWorkflow(workflowId).stream().map(ArtifactResponse::from).toList();
	}

	record WriteFileRequest(@NotBlank @Size(max = 2048) String relativePath,
			@NotBlank @Size(max = 1000000) String content) {
	}

	record ArtifactResponse(UUID id, UUID workflowId, UUID worktreeId, String artifactType,
			String relativePath, String sha256, String operation, Instant createdAt) {
		static ArtifactResponse from(Artifact artifact) {
			return new ArtifactResponse(artifact.getId(), artifact.getWorkflowId(),
					artifact.getWorktreeId(), artifact.getArtifactType(), artifact.getRelativePath(),
					artifact.getSha256(), artifact.getOperation(), artifact.getCreatedAt());
		}
	}
}
