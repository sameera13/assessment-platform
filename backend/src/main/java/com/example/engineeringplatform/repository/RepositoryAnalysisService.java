package com.example.engineeringplatform.repository;

import java.io.IOException;
import java.util.UUID;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RepositoryAnalysisService {

	private final ProjectRepository projects;
	private final RepositoryAnalysisRepository analyses;
	private final RepositoryScanner scanner;
	private final ObjectMapper objectMapper;

	public RepositoryAnalysisService(ProjectRepository projects, RepositoryAnalysisRepository analyses,
			RepositoryScanner scanner, ObjectMapper objectMapper) {
		this.projects = projects;
		this.analyses = analyses;
		this.scanner = scanner;
		this.objectMapper = objectMapper;
	}

	@Transactional
	public RepositoryAnalysis analyze(UUID projectId) {
		Project project = projects.findById(projectId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
		RepositoryScanner.ScanResult scan;
		try {
			scan = scanner.scan(project.getRepositoryLocation());
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
					"Repository cannot be read: " + exception.getMessage());
		}
		String json;
		try {
			json = objectMapper.writeValueAsString(scan.summary());
		} catch (JacksonException exception) {
			throw new IllegalStateException("Could not serialize repository analysis", exception);
		}
		return analyses.save(new RepositoryAnalysis(projectId, project.getRepositoryLocation(),
				"ANALYZED", json, scan.filesScanned()));
	}

	public RepositoryAnalysis latest(UUID projectId) {
		if (!projects.existsById(projectId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
		}
		return analyses.findFirstByProjectIdOrderByCreatedAtDesc(projectId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"Repository has not been analyzed"));
	}
}
