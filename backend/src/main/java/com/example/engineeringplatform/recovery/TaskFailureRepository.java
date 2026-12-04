package com.example.engineeringplatform.recovery;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskFailureRepository extends JpaRepository<TaskFailure, UUID> {
	List<TaskFailure> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
