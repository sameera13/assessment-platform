package com.example.engineeringplatform.requirement;

import java.util.UUID;

import com.example.engineeringplatform.project.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RequirementService {

	private final ProjectRepository projects;
	private final RequirementRepository requirements;
	private final RequirementVersionRepository versions;

	public RequirementService(ProjectRepository projects, RequirementRepository requirements,
			RequirementVersionRepository versions) {
		this.projects = projects;
		this.requirements = requirements;
		this.versions = versions;
	}

	@Transactional
	Requirement submit(UUID projectId, String originalText) {
		if (!projects.existsById(projectId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
		}
		Requirement requirement = requirements.saveAndFlush(new Requirement(projectId, originalText));
		versions.save(new RequirementVersion(requirement));
		return requirement;
	}

	public Requirement find(UUID id) {
		return requirements.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
	}

	@Transactional
	public RequirementVersion revise(UUID id, int expectedVersion, String inputText, String changeReason) {
		requirements.lockById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
		RequirementVersion current = versions.findFirstByRequirementIdOrderByVersionNumberDesc(id)
				.orElseThrow(() -> new IllegalStateException("Requirement has no initial version: " + id));
		if (current.getVersionNumber() != expectedVersion) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Requirement version has changed; reload history");
		}
		if (expectedVersion == Integer.MAX_VALUE) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Requirement version limit reached");
		}
		return versions.save(new RequirementVersion(id, expectedVersion + 1, inputText, changeReason));
	}
}
