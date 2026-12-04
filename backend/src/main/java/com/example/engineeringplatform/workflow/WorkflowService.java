package com.example.engineeringplatform.workflow;

import java.util.List;
import java.util.UUID;

import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.planning.TaskPlanningService;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WorkflowService {

	private final RequirementRepository requirements;
	private final RequirementVersionRepository versions;
	private final EngineeringTaskRepository tasks;
	private final TaskPlanningService planning;
	private final WorkflowRepository workflows;
	private final WorkflowEventRepository events;

	public WorkflowService(RequirementRepository requirements, RequirementVersionRepository versions,
			EngineeringTaskRepository tasks, TaskPlanningService planning,
			WorkflowRepository workflows, WorkflowEventRepository events) {
		this.requirements = requirements;
		this.versions = versions;
		this.tasks = tasks;
		this.planning = planning;
		this.workflows = workflows;
		this.events = events;
	}

	@Transactional
	public Workflow start(UUID requirementId) {
		if (!requirements.existsById(requirementId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found");
		}
		var latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Requirement has no version"));
		var existing = workflows.findFirstByRequirementIdOrderByCreatedAtDesc(requirementId);
		if (existing.isPresent() && List.of("RUNNING", "WAITING_APPROVAL", "STOPPED").contains(existing.get().getStatus())) {
			return existing.get();
		}

		if (tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId).isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Create the task plan before starting");
		}
		Workflow workflow = workflows.save(new Workflow(requirementId, latest.getId()));
		events.save(new WorkflowEvent(workflow.getId(), "WORKFLOW_STARTED", "system",
				"Workflow created for requirement version " + latest.getVersionNumber()));
		return workflow;
	}

	@Transactional
	public Workflow stop(UUID workflowId) {
		Workflow workflow = get(workflowId);
		if (!"RUNNING".equals(workflow.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a running workflow can be stopped");
		}
		workflow.setStatus("STOPPED");
		workflow.setCurrentStage("SAFE_STOP");
		events.save(new WorkflowEvent(workflowId, "SAFE_STOP", "operator",
				"Workflow stopped explicitly"));
		return workflow;
	}

	@Transactional
	public Workflow resume(UUID workflowId) {
		Workflow workflow = get(workflowId);
		if (!"STOPPED".equals(workflow.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a stopped workflow can resume");
		}
		workflow.setStatus("RUNNING");
		workflow.setCurrentStage("TASK_EXECUTION");
		events.save(new WorkflowEvent(workflowId, "WORKFLOW_RESUMED", "operator",
				"Workflow resumed from a safe stop"));
		return workflow;
	}

	@Transactional
	public Workflow completeTask(UUID workflowId, UUID taskId) {
		Workflow workflow = get(workflowId);
		if (!"RUNNING".equals(workflow.getStatus())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Workflow is not running");
		}
		EngineeringTask task = tasks.findById(taskId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found"));
		if (!task.getRequirementId().equals(workflow.getRequirementId())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Task belongs to another requirement");
		}
		task.setStatus("COMPLETED");
		tasks.save(task);
		events.save(new WorkflowEvent(workflowId, "TASK_COMPLETED", "task_agent",
				task.getTaskKey() + ": " + task.getTitle()));

		List<TaskPlanningService.TaskWithDependencies> plan = planning.getPlan(workflow.getRequirementId());
		boolean allComplete = plan.stream().allMatch(item -> "COMPLETED".equals(item.status())
				|| item.id().equals(taskId));
		if (allComplete) {
			workflow.setStatus("COMPLETED");
			workflow.setCurrentStage("END");
			events.save(new WorkflowEvent(workflowId, "WORKFLOW_COMPLETED", "system",
					"All engineering tasks completed"));
		} else {
			workflow.setCurrentStage("TASK_SYNCHRONIZATION");
			events.save(new WorkflowEvent(workflowId, "TASK_SYNCHRONIZED", "system",
					"Remaining ready tasks recalculated"));
		}
		return workflow;
	}

	public Workflow get(UUID workflowId) {
		return workflows.findById(workflowId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workflow not found"));
	}

	public List<WorkflowEvent> events(UUID workflowId) {
		get(workflowId);
		return events.findByWorkflowIdOrderByCreatedAtAsc(workflowId);
	}
}
