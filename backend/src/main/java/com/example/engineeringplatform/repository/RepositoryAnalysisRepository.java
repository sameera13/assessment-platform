package com.example.engineeringplatform.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryAnalysisRepository extends JpaRepository<RepositoryAnalysis, UUID> {
	Optional<RepositoryAnalysis> findFirstByProjectIdOrderByCreatedAtDesc(UUID projectId);
	Page<RepositoryAnalysis> findByProjectId(UUID projectId, Pageable pageable);
}
