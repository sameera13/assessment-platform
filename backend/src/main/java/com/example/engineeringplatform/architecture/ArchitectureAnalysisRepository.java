package com.example.engineeringplatform.architecture;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ArchitectureAnalysisRepository extends JpaRepository<ArchitectureAnalysis, UUID> {
	Optional<ArchitectureAnalysis> findByRequirementVersionId(UUID requirementVersionId);
}
