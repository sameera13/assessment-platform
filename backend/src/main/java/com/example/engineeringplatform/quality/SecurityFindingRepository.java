package com.example.engineeringplatform.quality;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityFindingRepository extends JpaRepository<SecurityFinding, UUID> {
	List<SecurityFinding> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
