package com.example.engineeringplatform.governance;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRepository extends JpaRepository<Approval, UUID> {
	List<Approval> findByWorkflowIdOrderByRequestedAtAsc(UUID workflowId);
	List<Approval> findByStatusOrderByRequestedAtAsc(String status);
}
