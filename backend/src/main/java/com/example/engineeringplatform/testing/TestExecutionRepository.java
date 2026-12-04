package com.example.engineeringplatform.testing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TestExecutionRepository extends JpaRepository<TestExecution, UUID> {
	List<TestExecution> findByWorkflowIdOrderByStartedAtAsc(UUID workflowId);
}
