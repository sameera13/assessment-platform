package com.example.engineeringplatform.replanning;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.planning.TaskPlanningService;
import com.example.engineeringplatform.architecture.ArchitectureAnalysis;
import com.example.engineeringplatform.architecture.ArchitectureAnalysisService;
import com.example.engineeringplatform.requirement.RequirementService;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEvent;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReplanningService {

	private final RequirementService requirements;
	private final RequirementVersionRepository versions;
	private final EngineeringTaskRepository tasks;
	private final TaskPlanningService planning;
	private final WorkflowRepository workflows;
	private final WorkflowEventRepository events;
	private final ReplanRepository replans;
	private final ArchitectureAnalysisService architecture;

	public ReplanningService(RequirementService requirements, RequirementVersionRepository versions,
			EngineeringTaskRepository tasks, TaskPlanningService planning,
			WorkflowRepository workflows, WorkflowEventRepository events, ReplanRepository replans,
			ArchitectureAnalysisService architecture) {
		this.requirements = requirements;
		this.versions = versions;
		this.tasks = tasks;
		this.planning = planning;
		this.workflows = workflows;
		this.events = events;
		this.replans = replans;
		this.architecture = architecture;
	}

	@Transactional
	public ReplanResult replan(UUID workflowId, int expectedVersion, String revisedText, String reason) {
		Workflow workflow = workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
		if (!revisedText.trim().isEmpty() && revisedText.trim().length() > 10000) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revised text exceeds 10000 characters");
		}

		RequirementVersion from = versions.findById(workflow.getRequirementVersionId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Workflow requirement version not found"));
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(
				workflow.getRequirementId())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Requirement has no version"));
		if (latest.getVersionNumber() != expectedVersion) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Requirement version changed; reload version history");
		}

		ArchitectureAnalysis architectureSnapshot = architecture.find(workflow.getRequirementId());

		RequirementVersion to = requirements.revise(workflow.getRequirementId(), expectedVersion,
				revisedText.trim(), reason);

		List<EngineeringTask> currentTasks = tasks.findByRequirementIdOrderByTaskKeyAsc(
				workflow.getRequirementId());
		List<UUID> preserved = new ArrayList<>();
		List<UUID> stale = new ArrayList<>();
		Set<String> preservedKeys = currentTasks.stream()
				.filter(task -> "COMPLETED".equals(task.getStatus()))
				.map(EngineeringTask::getTaskKey)
				.collect(Collectors.toSet());
		for (EngineeringTask task : currentTasks) {
			if ("COMPLETED".equals(task.getStatus())) {
				preserved.add(task.getId());
			} else {
				task.setStatus("STALE");
				stale.add(task.getId());
			}
		}

		Replan replan = replans.save(new Replan(workflowId, from.getId(), to.getId(), reason.trim(),
				stale.stream().map(UUID::toString).collect(Collectors.joining(",")),
				preserved.stream().map(UUID::toString).collect(Collectors.joining(","))));
		workflow.setStatus("REPLANNING");
		workflow.setCurrentStage("REPLANNING");
		workflow.incrementRetry();
		events.save(new WorkflowEvent(workflowId, "DYNAMIC_REPLAN", "planning",
				"Requirement changed from version " + from.getVersionNumber()
						+ " to " + to.getVersionNumber() + ": " + reason));

		return new ReplanResult(replan,
				planning.createPlanPreservingCompleted(workflow.getRequirementId(), preservedKeys,
						architectureSnapshot));
	}

	public List<Replan> history(UUID workflowId) {
		if (!workflows.existsById(workflowId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found");
		}
		return replans.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}

	public record ReplanResult(Replan replan, List<TaskPlanningService.TaskWithDependencies> revisedPlan) {
	}
}
