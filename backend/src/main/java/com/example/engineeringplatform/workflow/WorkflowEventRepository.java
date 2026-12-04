package com.example.engineeringplatform.workflow;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowEventRepository extends JpaRepository<WorkflowEvent, UUID> {
	List<WorkflowEvent> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
