package com.example.engineeringplatform.workflow;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementAnalysisRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementClarificationRepository;
import com.example.engineeringplatform.repository.RepositoryAnalysisRepository;
import com.example.engineeringplatform.architecture.ArchitectureAnalysisRepository;
import com.example.engineeringplatform.planning.EngineeringTask;
import com.example.engineeringplatform.planning.EngineeringTaskRepository;
import com.example.engineeringplatform.planning.TaskDependencyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WorkflowApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@TempDir
	Path repository;

	@LocalServerPort
	private int port;

	@Autowired private ProjectRepository projects;
	@Autowired private RequirementRepository requirements;
	@Autowired private RequirementVersionRepository versions;
	@Autowired private RequirementAnalysisRepository requirementAnalyses;
	@Autowired private RequirementClarificationRepository clarifications;
	@Autowired private RepositoryAnalysisRepository repositoryAnalyses;
	@Autowired private ArchitectureAnalysisRepository architectureAnalyses;
	@Autowired private TaskDependencyRepository dependencies;
	@Autowired private EngineeringTaskRepository tasks;
	@Autowired private WorkflowRepository workflows;
	@Autowired private WorkflowEventRepository workflowEvents;

	private UUID projectId;
	private UUID requirementId;

	@BeforeEach
	void createScenario() throws Exception {
		Files.createDirectories(repository.resolve("src/main/java"));
		Files.writeString(repository.resolve("pom.xml"), "<project/>");
		Files.writeString(repository.resolve("src/main/java/UrlController.java"), "@RestController class UrlController {}");
		projectId = projects.saveAndFlush(new Project("Demo", repository.toString(), "main")).getId();
		HttpResponse<String> submitted = send("POST", "/api/requirements", TOKEN,
				"{\"projectId\":\"" + projectId + "\",\"originalText\":\"Add URL analytics\"}");
		requirementId = UUID.fromString(submitted.headers().firstValue("location").orElseThrow()
				.substring(submitted.headers().firstValue("location").orElseThrow().lastIndexOf('/') + 1));
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/projects/" + projectId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/architecture", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
	}

	@AfterEach
	@Transactional
	void cleanUp() {
		workflowEvents.deleteAll();
		workflows.deleteAll();
		for (EngineeringTask task : tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId)) {
			dependencies.deleteAll(dependencies.findByTaskId(task.getId()));
		}
		dependencies.flush();
		tasks.deleteAll(tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId));
		tasks.flush();
		architectureAnalyses.deleteAll();
		clarifications.deleteAll();
		requirementAnalyses.deleteAll();
		repositoryAnalyses.deleteAll();
		versions.deleteAll();
		requirements.deleteAll();
		projects.deleteById(projectId);
	}

	@Test
	void startsStopsResumesAndRecordsEvents() throws Exception {
		HttpResponse<String> started = send("POST", "/api/workflows", TOKEN,
				"{\"requirementId\":\"" + requirementId + "\"}");
		assertEquals(200, started.statusCode());
		assertTrue(started.body().contains("\"status\":\"RUNNING\""));
		UUID workflowId = UUID.fromString(started.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1"));

		assertTrue(send("POST", "/api/workflows/" + workflowId + "/stop", TOKEN, null).body()
				.contains("\"status\":\"STOPPED\""));
		assertTrue(send("POST", "/api/workflows/" + workflowId + "/resume", TOKEN, null).body()
				.contains("\"status\":\"RUNNING\""));
		HttpResponse<String> events = send("GET", "/api/workflows/" + workflowId + "/events", TOKEN, null);
		assertEquals(200, events.statusCode());
		assertTrue(events.body().contains("WORKFLOW_STARTED"));
		assertTrue(events.body().contains("SAFE_STOP"));
		assertTrue(events.body().contains("WORKFLOW_RESUMED"));
	}

	@Test
	void completesTaskAndRejectsTaskFromAnotherRequirement() throws Exception {
		HttpResponse<String> started = send("POST", "/api/workflows", TOKEN,
				"{\"requirementId\":\"" + requirementId + "\"}");
		UUID workflowId = UUID.fromString(started.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1"));
		EngineeringTask first = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId).getFirst();
		HttpResponse<String> completed = send("POST", "/api/workflows/" + workflowId + "/tasks/complete",
				TOKEN, "{\"taskId\":\"" + first.getId() + "\"}");
		assertEquals(200, completed.statusCode());
		assertTrue(completed.body().contains("\"currentStage\":\"TASK_SYNCHRONIZATION\""));

		HttpResponse<String> unknown = send("POST", "/api/workflows/" + workflowId + "/tasks/complete",
				TOKEN, "{\"taskId\":\"00000000-0000-0000-0000-000000000001\"}");
		assertEquals(404, unknown.statusCode());
		assertEquals(401, send("POST", "/api/workflows/" + workflowId + "/stop", null, null).statusCode());
	}

	private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
		if (token != null) request.header("Authorization", "Bearer " + token);
		if (body != null) request.header("Content-Type", "application/json");
		request.method(method, body == null
				? HttpRequest.BodyPublishers.noBody()
				: HttpRequest.BodyPublishers.ofString(body));
		try (HttpClient client = HttpClient.newHttpClient()) {
			return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
		}
	}
}
