package com.example.engineeringplatform.reporting;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportingController {

	private final MetricsService metrics;
	private final EngineeringReportService reports;

	public ReportingController(MetricsService metrics, EngineeringReportService reports) {
		this.metrics = metrics;
		this.reports = reports;
	}

	@GetMapping("/api/workflows/{workflowId}/metrics")
	MetricsService.MetricsSnapshot workflowMetrics(@PathVariable UUID workflowId) {
		return metrics.metrics(workflowId);
	}

	@GetMapping("/api/workflows/{workflowId}/report")
	EngineeringReportService.EngineeringReport report(@PathVariable UUID workflowId) {
		return reports.report(workflowId);
	}

	@GetMapping("/api/metrics")
	GlobalMetricsSnapshot global() {
		return new GlobalMetricsSnapshot("Use workflowId filters for detailed metrics");
	}

	record GlobalMetricsSnapshot(String guidance) {
	}
}
