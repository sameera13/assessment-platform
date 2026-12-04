package com.example.engineeringplatform.quality;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewReportRepository extends JpaRepository<ReviewReport, UUID> {
	List<ReviewReport> findByWorkflowIdOrderByCreatedAtAsc(UUID workflowId);
}
