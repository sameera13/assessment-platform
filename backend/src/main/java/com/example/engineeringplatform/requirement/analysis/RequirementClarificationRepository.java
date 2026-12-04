package com.example.engineeringplatform.requirement.analysis;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RequirementClarificationRepository extends JpaRepository<RequirementClarification, UUID> {
}
