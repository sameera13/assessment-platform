package com.example.engineeringplatform.documentation;

import java.time.Instant;
import java.util.UUID;

import com.example.engineeringplatform.coding.Artifact;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DocumentationAgentController {

	private final DocumentationAgentService service;

	public DocumentationAgentController(DocumentationAgentService service) {
		this.service = service;
	}

	@PostMapping("/api/workflows/{workflowId}/worktrees/{worktreeId}/documentation")
	DocumentationResponse generate(@PathVariable UUID workflowId,
			@PathVariable UUID worktreeId) {
		return DocumentationResponse.from(
				service.generateEngineeringSummary(workflowId, worktreeId));
	}

	record DocumentationResponse(UUID id, UUID workflowId, UUID worktreeId,
			String relativePath, String sha256, String operation, Instant createdAt) {
		static DocumentationResponse from(Artifact artifact) {
			return new DocumentationResponse(artifact.getId(), artifact.getWorkflowId(),
					artifact.getWorktreeId(), artifact.getRelativePath(), artifact.getSha256(),
					artifact.getOperation(), artifact.getCreatedAt());
		}
	}
}
