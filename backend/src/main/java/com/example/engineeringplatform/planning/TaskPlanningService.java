package com.example.engineeringplatform.planning;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.example.engineeringplatform.architecture.ArchitectureAnalysis;
import com.example.engineeringplatform.architecture.ArchitectureAnalysisService;
import com.example.engineeringplatform.requirement.Requirement;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class TaskPlanningService {

	private final RequirementRepository requirements;
	private final RequirementVersionRepository versions;
	private final ArchitectureAnalysisService architecture;
	private final EngineeringTaskRepository tasks;
	private final TaskDependencyRepository dependencies;
	private final ObjectMapper objectMapper;

	public TaskPlanningService(RequirementRepository requirements, RequirementVersionRepository versions,
			ArchitectureAnalysisService architecture, EngineeringTaskRepository tasks,
			TaskDependencyRepository dependencies, ObjectMapper objectMapper) {
		this.requirements = requirements;
		this.versions = versions;
		this.architecture = architecture;
		this.tasks = tasks;
		this.dependencies = dependencies;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public List<TaskWithDependencies> createPlan(UUID requirementId) {
		return createPlan(requirementId, Set.of());
	}

	@Transactional
	public List<TaskWithDependencies> createPlanPreservingCompleted(UUID requirementId,
			Set<String> preservedTaskKeys) {
		return createPlan(requirementId, preservedTaskKeys);
	}

	@Transactional
	public List<TaskWithDependencies> createPlanPreservingCompleted(UUID requirementId,
				Set<String> preservedTaskKeys, ArchitectureAnalysis architectureAnalysis) {
		return createPlan(requirementId, preservedTaskKeys, architectureAnalysis);
	}

	private List<TaskWithDependencies> createPlan(UUID requirementId, Set<String> preservedTaskKeys) {
		ArchitectureAnalysis architectureAnalysis = architecture.find(requirementId);
		return createPlan(requirementId, preservedTaskKeys, architectureAnalysis);
	}

	private List<TaskWithDependencies> createPlan(UUID requirementId, Set<String> preservedTaskKeys,
				ArchitectureAnalysis architectureAnalysis) {
		Requirement requirement = requirements.findById(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		RequirementVersion latest = versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"Requirement has no version"));

		List<EngineeringTask> existingTasks = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId);
		for (EngineeringTask existingTask : existingTasks) {
			List<TaskDependency> existingEdges = dependencies.findByTaskId(existingTask.getId());
			dependencies.deleteAll(existingEdges);
		}
		dependencies.flush();
		tasks.deleteAll(existingTasks);
		tasks.flush();

		LinkedHashMap<String, EngineeringTask> generated = new LinkedHashMap<>();
		generated.put("T1", new EngineeringTask(requirementId, latest.getId(),
				"T1", "Validate implementation impact",
				"Verify relevant repository modules and identify the smallest reviewable change.",
				"architecture_agent", "HIGH",
				"Validated impact report and affected-file list",
				"Impacted modules and regression areas are identified.", false));

		boolean databaseImpact = hasDatabaseImpact(architectureAnalysis);
		if (databaseImpact) {
			generated.put("T2", new EngineeringTask(requirementId, latest.getId(),
					"T2", "Update persistence and migration",
					"Implement database or domain-model changes only where the architecture report identifies impact.",
					"coding_agent", "HIGH",
					"Updated model and migration",
					"Existing records remain valid and migrations are backward-reviewed.", false));
		}

		generated.put("T3", new EngineeringTask(requirementId, latest.getId(),
				"T3", "Implement application behavior",
				"Implement the requirement in the affected application modules.",
				"coding_agent", "HIGH",
				"Source-code changes and implementation summary",
				"The explicit acceptance criteria are addressed.", false));
		generated.put("T4", new EngineeringTask(requirementId, latest.getId(),
				"T4", "Add and run focused tests",
				"Add unit and integration coverage, run regressions, and retain evidence.",
				"testing_agent", "HIGH",
				"Test files and test execution report",
				"Relevant tests pass or failures are explicitly recorded.", false));
		generated.put("T5", new EngineeringTask(requirementId, latest.getId(),
				"T5", "Review security and policy",
				"Review the implementation for authorization, validation, injection, and unsafe execution.",
				"security_agent", "HIGH",
				"Security findings and disposition",
				"Critical findings are absent or explicitly blocked.", true));
		generated.put("T6", new EngineeringTask(requirementId, latest.getId(),
				"T6", "Update documentation and review",
				"Update API/setup documentation and perform final acceptance review.",
				"documentation_agent", "MEDIUM",
				"Documentation and engineering review report",
				"Changes, tests, risks, and limitations are reviewable.", true));

		for (EngineeringTask task : generated.values()) {
			tasks.save(task);
			if (preservedTaskKeys.contains(task.getTaskKey())) {
				task.setStatus("COMPLETED");
				tasks.save(task);
			}
		}

		LinkedHashMap<String, List<String>> graph = new LinkedHashMap<>();
		graph.put("T1", List.of());
		if (databaseImpact) {
			graph.put("T2", List.of("T1"));
			graph.put("T3", List.of("T1", "T2"));
		} else {
			graph.put("T3", List.of("T1"));
		}
		graph.put("T4", List.of("T3"));
		graph.put("T5", List.of("T4"));
		graph.put("T6", List.of("T4", "T5"));

		validateGraph(graph);
		for (Map.Entry<String, List<String>> entry : graph.entrySet()) {
			EngineeringTask task = generated.get(entry.getKey());
			for (String dependencyKey : entry.getValue()) {
				EngineeringTask dependency = generated.get(dependencyKey);
				dependencies.save(new TaskDependency(task.getId(), dependency.getId()));
			}
		}
		return getPlan(requirementId);
	}

	@Transactional(readOnly = true)
	public List<TaskWithDependencies> getPlan(UUID requirementId) {
		if (!requirements.existsById(requirementId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found");
		}
		List<EngineeringTask> ordered = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId);
		if (ordered.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No engineering plan exists");
		}
		List<TaskWithDependencies> result = new ArrayList<>();
		for (EngineeringTask task : ordered) {
			List<String> keys = dependencies.findByTaskId(task.getId()).stream()
					.map(edge -> tasks.findById(edge.getDependsOnTaskId())
							.map(EngineeringTask::getTaskKey)
							.orElseThrow(() -> new IllegalStateException("Missing task dependency")))
					.sorted()
					.toList();
			result.add(TaskWithDependencies.from(task, keys));
		}
		return result;
	}

	@Transactional(readOnly = true)
	public List<TaskWithDependencies> readyTasks(UUID requirementId) {
		List<TaskWithDependencies> plan = getPlan(requirementId);
		Map<String, TaskWithDependencies> byKey = new LinkedHashMap<>();
		for (TaskWithDependencies task : plan) byKey.put(task.taskKey(), task);

		List<TaskWithDependencies> ready = new ArrayList<>();
		for (TaskWithDependencies task : plan) {
			if (!"PENDING".equals(task.status())) continue;
			boolean dependenciesComplete = task.dependencies().stream()
					.allMatch(key -> "COMPLETED".equals(byKey.get(key).status()));
			if (dependenciesComplete) ready.add(task);
		}
		return ready;
	}

	private boolean hasDatabaseImpact(ArchitectureAnalysis analysis) {
		try {
			JsonNode summary = objectMapper.readTree(analysis.getSummaryJson());
			String impact = summary.path("databaseImpact").asText("");
			return impact.toLowerCase().contains("possible");
		} catch (Exception exception) {
			throw new IllegalStateException("Stored architecture analysis is invalid", exception);
		}
	}

	private void validateGraph(Map<String, List<String>> graph) {
		LinkedHashMap<String, Integer> indegree = new LinkedHashMap<>();
		LinkedHashMap<String, List<String>> outgoing = new LinkedHashMap<>();
		for (String key : graph.keySet()) {
			indegree.put(key, graph.get(key).size());
			outgoing.put(key, new ArrayList<>());
		}
		for (Map.Entry<String, List<String>> entry : graph.entrySet()) {
			for (String dependency : entry.getValue()) {
				if (!indegree.containsKey(dependency)) {
					throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
							"Unknown dependency: " + dependency);
				}
				outgoing.get(dependency).add(entry.getKey());
			}
		}
		ArrayDeque<String> ready = new ArrayDeque<>();
		for (Map.Entry<String, Integer> entry : indegree.entrySet()) {
			if (entry.getValue() == 0) ready.add(entry.getKey());
		}
		int visited = 0;
		while (!ready.isEmpty()) {
			String key = ready.removeFirst();
			visited++;
			for (String dependent : outgoing.get(key)) {
				int next = indegree.merge(dependent, -1, Integer::sum);
				if (next == 0) ready.add(dependent);
			}
		}
		if (visited != graph.size()) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Task dependency graph contains a cycle");
		}
	}

	public record TaskWithDependencies(UUID id, String taskKey, String title, String description,
			String assignedAgent, String priority, String expectedOutput, String acceptanceCriteria,
			String status, int retryCount, boolean approvalRequired, List<String> dependencies) {
		static TaskWithDependencies from(EngineeringTask task, List<String> dependencies) {
			return new TaskWithDependencies(task.getId(), task.getTaskKey(), task.getTitle(),
					task.getDescription(), task.getAssignedAgent(), task.getPriority(),
					task.getExpectedOutput(), task.getAcceptanceCriteria(), task.getStatus(),
					task.getRetryCount(), task.isApprovalRequired(), dependencies);
		}
	}
}
