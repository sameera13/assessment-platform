package com.example.engineeringplatform.planning;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EngineeringTaskRepository extends JpaRepository<EngineeringTask, UUID> {
	List<EngineeringTask> findByRequirementIdOrderByTaskKeyAsc(UUID requirementId);
	void deleteByRequirementId(UUID requirementId);
}
