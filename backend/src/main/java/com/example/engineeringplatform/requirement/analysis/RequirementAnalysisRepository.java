package com.example.engineeringplatform.requirement.analysis;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RequirementAnalysisRepository extends JpaRepository<RequirementAnalysis, UUID> {
	Optional<RequirementAnalysis> findByRequirementVersionId(UUID requirementVersionId);
}
