package com.example.engineeringplatform.planning;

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
class TaskPlanningApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@TempDir
	Path repository;

	@LocalServerPort
	private int port;

	@Autowired
	private ProjectRepository projects;

	@Autowired
	private RequirementRepository requirements;

	@Autowired
	private RequirementVersionRepository versions;

	@Autowired
	private RequirementAnalysisRepository requirementAnalyses;

	@Autowired
	private RequirementClarificationRepository clarifications;

	@Autowired
	private RepositoryAnalysisRepository repositoryAnalyses;

	@Autowired
	private ArchitectureAnalysisRepository architectureAnalyses;

	@Autowired
	private TaskDependencyRepository dependencies;

	@Autowired
	private EngineeringTaskRepository tasks;

	private UUID projectId;
	private UUID requirementId;

	@BeforeEach
	void createAnalyzedScenario() throws Exception {
		Files.createDirectories(repository.resolve("src/main/java/com/example"));
		Files.createDirectories(repository.resolve("src/test/java/com/example"));
		Files.writeString(repository.resolve("pom.xml"), "<project><dependency>spring</dependency></project>");
		Files.writeString(repository.resolve("src/main/java/com/example/UrlController.java"),
				"@RestController public class UrlController {}");
		Files.writeString(repository.resolve("src/main/java/com/example/Url.java"),
				"public class Url {}");
		Files.writeString(repository.resolve("src/test/java/com/example/UrlTest.java"),
				"public class UrlTest {}");

		projectId = projects.saveAndFlush(new Project("Demo", repository.toString(), "main")).getId();
		HttpResponse<String> submitted = send("POST", "/api/requirements", TOKEN,
				"{\"projectId\":\"" + projectId + "\",\"originalText\":\"Add URL analytics\"}");
		assertEquals(201, submitted.statusCode());
		String location = submitted.headers().firstValue("location").orElseThrow();
		requirementId = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/projects/" + projectId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/architecture", TOKEN, null)
				.statusCode());
	}

	@AfterEach
	@Transactional
	void cleanUp() {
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
	void createsAcyclicPlanAndIdentifiesReadyTask() throws Exception {
		HttpResponse<String> response = send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null);
		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("\"taskKey\":\"T1\""));
		assertTrue(response.body().contains("\"assignedAgent\":\"architecture_agent\""));
		assertTrue(response.body().contains("\"taskKey\":\"T4\""));
		assertTrue(response.body().contains("\"approvalRequired\":true"));

		HttpResponse<String> ready = send("GET", "/api/requirements/" + requirementId + "/plan/ready", TOKEN, null);
		assertEquals(200, ready.statusCode());
		assertTrue(ready.body().contains("\"taskKey\":\"T1\""));
		assertEquals(200, send("GET", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
	}

	@Test
	void recreatingPlanReplacesPreviousTasksAndDependencies() throws Exception {
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
		int firstCount = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId).size();
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
		int secondCount = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId).size();
		assertEquals(firstCount, secondCount);
		assertEquals(5, secondCount);
	}

	@Test
	void marksTasksWithCompletedDependenciesReady() throws Exception {
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
		EngineeringTask t1 = tasks.findByRequirementIdOrderByTaskKeyAsc(requirementId).stream()
				.filter(task -> task.getTaskKey().equals("T1")).findFirst().orElseThrow();
		t1.setStatus("COMPLETED");
		tasks.save(t1);

		HttpResponse<String> ready = send("GET", "/api/requirements/" + requirementId + "/plan/ready", TOKEN, null);
		assertEquals(200, ready.statusCode());
		assertTrue(ready.body().contains("\"taskKey\":\"T3\""));
		assertTrue(!ready.body().contains("\"taskKey\":\"T1\""));
	}

	@Test
	void rejectsUnknownRequirementAndMissingPlan() throws Exception {
		UUID unknown = UUID.fromString("00000000-0000-0000-0000-000000000001");
		assertEquals(404, send("POST", "/api/requirements/" + unknown + "/plan", TOKEN, null).statusCode());
		assertEquals(404, send("GET", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
		assertEquals(401, send("POST", "/api/requirements/" + requirementId + "/plan", null, null).statusCode());
	}

	private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		if (body != null) {
			request.header("Content-Type", "application/json");
		}
		request.method(method, body == null
				? HttpRequest.BodyPublishers.noBody()
				: HttpRequest.BodyPublishers.ofString(body));
		try (HttpClient client = HttpClient.newHttpClient()) {
			return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
		}
	}
}
