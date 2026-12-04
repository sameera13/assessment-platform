package com.example.engineeringplatform.project;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/projects")
class ProjectController {

	private final ProjectRepository projects;

	ProjectController(ProjectRepository projects) {
		this.projects = projects;
	}

	@PostMapping
	ResponseEntity<ProjectResponse> create(@Valid @RequestBody CreateProjectRequest request) {
		Project project = projects.save(new Project(request.name(), request.repositoryLocation(), request.defaultBranch()));
		return ResponseEntity.created(URI.create("/api/projects/" + project.getId()))
				.body(ProjectResponse.from(project));
	}

	@GetMapping
	ProjectPage list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		if (page < 0 || size < 1 || size > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be non-negative and size must be 1-100");
		}
		Page<Project> results = projects.findAll(PageRequest.of(page, size,
				Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))));
		return new ProjectPage(results.getContent().stream().map(ProjectResponse::from).toList(),
				results.getNumber(), results.getSize(), results.getTotalElements(), results.getTotalPages());
	}

	@GetMapping("/{id}")
	ProjectResponse get(@PathVariable UUID id) {
		return projects.findById(id).map(ProjectResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
	}

	record CreateProjectRequest(
			@NotBlank @Size(max = 200) String name,
			@NotBlank @Size(max = 2048) String repositoryLocation,
			@NotBlank @Size(max = 255) String defaultBranch) {
	}

	record ProjectResponse(UUID id, String name, String repositoryLocation, String defaultBranch, Instant createdAt) {
		static ProjectResponse from(Project project) {
			return new ProjectResponse(project.getId(), project.getName(), project.getRepositoryLocation(),
					project.getDefaultBranch(), project.getCreatedAt());
		}
	}

	record ProjectPage(List<ProjectResponse> items, int page, int size, long totalElements, int totalPages) {
	}
}
