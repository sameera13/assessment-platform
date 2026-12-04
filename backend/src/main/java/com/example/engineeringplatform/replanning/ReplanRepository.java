package com.example.engineeringplatform.replanning;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplanRepository extends JpaRepository<Replan, UUID> {
	List<Replan> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
