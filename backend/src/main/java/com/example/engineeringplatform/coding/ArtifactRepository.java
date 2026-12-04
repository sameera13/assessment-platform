package com.example.engineeringplatform.coding;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ArtifactRepository extends JpaRepository<Artifact, UUID> {
	List<Artifact> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
