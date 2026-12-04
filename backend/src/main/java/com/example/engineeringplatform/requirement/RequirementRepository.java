package com.example.engineeringplatform.requirement;

import java.util.UUID;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RequirementRepository extends JpaRepository<Requirement, UUID> {
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select requirement from Requirement requirement where requirement.id = :id")
	Optional<Requirement> lockById(@Param("id") UUID id);
}
