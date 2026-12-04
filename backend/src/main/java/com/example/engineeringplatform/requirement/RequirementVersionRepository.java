package com.example.engineeringplatform.requirement;

import java.util.UUID;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequirementVersionRepository extends JpaRepository<RequirementVersion, UUID> {
	Page<RequirementVersion> findByRequirementId(UUID requirementId, Pageable pageable);

	Optional<RequirementVersion> findFirstByRequirementIdOrderByVersionNumberDesc(UUID requirementId);

	Optional<RequirementVersion> findByRequirementIdAndVersionNumber(UUID requirementId, int versionNumber);
}
