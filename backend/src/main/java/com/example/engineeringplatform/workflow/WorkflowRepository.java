package com.example.engineeringplatform.workflow;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {
	Optional<Workflow> findFirstByRequirementIdOrderByCreatedAtDesc(UUID requirementId);
}
