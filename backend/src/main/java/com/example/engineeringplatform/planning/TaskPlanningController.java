package com.example.engineeringplatform.planning;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requirements")
public class TaskPlanningController {

	private final TaskPlanningService service;

	public TaskPlanningController(TaskPlanningService service) {
		this.service = service;
	}

	@PostMapping("/{id}/plan")
	ResponseEntity<List<TaskPlanningService.TaskWithDependencies>> create(@PathVariable UUID id) {
		return ResponseEntity.ok(service.createPlan(id));
	}

	@GetMapping("/{id}/plan")
	List<TaskPlanningService.TaskWithDependencies> get(@PathVariable UUID id) {
		return service.getPlan(id);
	}

	@GetMapping("/{id}/plan/ready")
	List<TaskPlanningService.TaskWithDependencies> ready(@PathVariable UUID id) {
		return service.readyTasks(id);
	}
}
