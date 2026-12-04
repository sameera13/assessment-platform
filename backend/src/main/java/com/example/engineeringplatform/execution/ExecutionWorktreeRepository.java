package com.example.engineeringplatform.execution;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExecutionWorktreeRepository extends JpaRepository<ExecutionWorktree, UUID> {
	List<ExecutionWorktree> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
