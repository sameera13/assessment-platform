package com.example.engineeringplatform.replanning;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.engineeringplatform.architecture.ArchitectureAnalysis;
import com.example.engineeringplatform.architecture.ArchitectureAnalysisService;
import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.planning.TaskPlanningService;
import com.example.engineeringplatform.requirement.RequirementService;
import com.example.engineeringplatform.requirement.RequirementVersion;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import com.example.engineeringplatform.workflow.Workflow;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
import com.example.engineeringplatform.workflow.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReplanningServiceTests {

	private RequirementService requirements;
	private RequirementVersionRepository versions;
	private EngineeringTaskRepository tasks;
	private TaskPlanningService planning;
	private WorkflowRepository workflows;
	private WorkflowEventRepository events;
	private ReplanRepository replans;
	private ArchitectureAnalysisService architecture;
	private ReplanningService service;

	@BeforeEach
	void setUp() {
		requirements = mock(RequirementService.class);
		versions = mock(RequirementVersionRepository.class);
		tasks = mock(EngineeringTaskRepository.class);
		planning = mock(TaskPlanningService.class);
		workflows = mock(WorkflowRepository.class);
		events = mock(WorkflowEventRepository.class);
		replans = mock(ReplanRepository.class);
		architecture = mock(ArchitectureAnalysisService.class);
		service = new ReplanningService(requirements, versions, tasks, planning, workflows,
				events, replans, architecture);
	}

	@Test
	void preservesCompletedTaskAndMarksIncompleteTaskStale() {
		UUID workflowId = UUID.randomUUID();
		UUID requirementId = UUID.randomUUID();
		UUID fromVersionId = UUID.randomUUID();
		UUID toVersionId = UUID.randomUUID();
		RequirementVersion from = mock(RequirementVersion.class);
		RequirementVersion latest = mock(RequirementVersion.class);
		RequirementVersion to = mock(RequirementVersion.class);
		when(from.getId()).thenReturn(fromVersionId);
		when(from.getVersionNumber()).thenReturn(1);
		when(latest.getVersionNumber()).thenReturn(1);
		when(to.getId()).thenReturn(toVersionId);
		when(to.getVersionNumber()).thenReturn(2);

		Workflow workflow = new Workflow(requirementId, fromVersionId);
		EngineeringTask completed = new EngineeringTask(requirementId, fromVersionId,
				"T1", "Analyze", "Analyze", "architecture_agent", "HIGH", "Report", "Done", false);
		completed.setStatus("COMPLETED");
		EngineeringTask stale = new EngineeringTask(requirementId, fromVersionId,
				"T3", "Implement", "Implement", "coding_agent", "HIGH", "Code", "Done", false);

		ArchitectureAnalysis snapshot = new ArchitectureAnalysis(requirementId, fromVersionId,
				UUID.randomUUID(), UUID.randomUUID(), "ANALYZED",
				"{\"databaseImpact\":\"No database impact identified\"}");

		when(workflows.findById(workflowId)).thenReturn(Optional.of(workflow));
		when(versions.findById(fromVersionId)).thenReturn(Optional.of(from));
		when(versions.findFirstByRequirementIdOrderByVersionNumberDesc(requirementId))
				.thenReturn(Optional.of(latest));
		when(requirements.revise(requirementId, 1, "Revised requirement", "New requirement"))
				.thenReturn(to);
		when(architecture.find(requirementId)).thenReturn(snapshot);
		when(tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId))
				.thenReturn(List.of(completed, stale));
		when(replans.save(any(Replan.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(planning.createPlanPreservingCompleted(any(), anySet(), any(ArchitectureAnalysis.class)))
				.thenReturn(List.of());

		ReplanningService.ReplanResult result = service.replan(workflowId, 1,
				"Revised requirement", "New requirement");

		assertEquals("STALE", stale.getStatus());
		assertTrue(result.replan().getPreservedTaskIds().contains(completed.getId().toString()));
		assertTrue(result.replan().getStaleTaskIds().contains(stale.getId().toString()));
		assertEquals("REPLANNING", workflow.getStatus());
		verify(events).save(any());
	}
}
