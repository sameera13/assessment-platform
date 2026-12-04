package com.example.engineeringplatform.quality;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QualityAgentController {

	private final QualityAgentService service;

	public QualityAgentController(QualityAgentService service) {
		this.service = service;
	}

	@PostMapping("/api/workflows/{workflowId}/worktrees/{worktreeId}/review")
	QualityReviewResponse review(@PathVariable UUID workflowId, @PathVariable UUID worktreeId) {
		return QualityReviewResponse.from(service.review(workflowId, worktreeId));
	}

	@GetMapping("/api/workflows/{workflowId}/security-findings")
	List<SecurityFindingResponse> findings(@PathVariable UUID workflowId) {
		return service.findings(workflowId).stream().map(SecurityFindingResponse::from).toList();
	}

	@GetMapping("/api/workflows/{workflowId}/review-reports")
	List<ReviewReportResponse> reports(@PathVariable UUID workflowId) {
		return service.reports(workflowId).stream().map(ReviewReportResponse::from).toList();
	}

	record QualityReviewResponse(UUID id, UUID workflowId, UUID worktreeId, String recommendation,
			String summary, int artifactCount, int testCount,
			List<SecurityFindingResponse> findings, Instant createdAt) {
		static QualityReviewResponse from(QualityAgentService.QualityReview review) {
			ReviewReport report = review.report();
			return new QualityReviewResponse(report.getId(), report.getWorkflowId(),
					report.getWorktreeId(), report.getRecommendation(), report.getSummary(),
					review.artifactCount(), review.testCount(),
					review.findings().stream().map(SecurityFindingResponse::from).toList(),
					report.getCreatedAt());
		}
	}

	record SecurityFindingResponse(UUID id, String severity, String ruleId, String relativePath,
			String description, String status, Instant createdAt) {
		static SecurityFindingResponse from(SecurityFinding finding) {
			return new SecurityFindingResponse(finding.getId(), finding.getSeverity(),
					finding.getRuleId(), finding.getRelativePath(), finding.getDescription(),
					finding.getStatus(), finding.getCreatedAt());
		}
	}

	record ReviewReportResponse(UUID id, UUID worktreeId, String recommendation,
			String summary, Instant createdAt) {
		static ReviewReportResponse from(ReviewReport report) {
			return new ReviewReportResponse(report.getId(), report.getWorktreeId(),
					report.getRecommendation(), report.getSummary(), report.getCreatedAt());
		}
	}
}
