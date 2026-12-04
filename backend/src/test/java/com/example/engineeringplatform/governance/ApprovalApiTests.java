package com.example.engineeringplatform.governance;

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
import com.example.engineeringplatform.workflow.WorkflowRepository;
import com.example.engineeringplatform.workflow.WorkflowEventRepository;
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
class ApprovalApiTests {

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
	@Autowired private ApprovalRepository approvals;

	private UUID projectId;
	private UUID requirementId;
	private UUID workflowId;

	@BeforeEach
	void createScenario() throws Exception {
		Files.createDirectories(repository.resolve("src/main/java"));
		Files.writeString(repository.resolve("pom.xml"), "<project/>");
		projectId = projects.saveAndFlush(new Project("Demo", repository.toString(), "main")).getId();
		HttpResponse<String> submitted = send("POST", "/api/requirements", TOKEN,
				"{\"projectId\":\"" + projectId + "\",\"originalText\":\"Add URL analytics\"}");
		requirementId = UUID.fromString(submitted.headers().firstValue("location").orElseThrow()
				.substring(submitted.headers().firstValue("location").orElseThrow().lastIndexOf('/') + 1));
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/projects/" + projectId + "/analyze", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/architecture", TOKEN, null).statusCode());
		assertEquals(200, send("POST", "/api/requirements/" + requirementId + "/plan", TOKEN, null).statusCode());
		HttpResponse<String> started = send("POST", "/api/workflows", TOKEN,
				"{\"requirementId\":\"" + requirementId + "\"}");
		workflowId = UUID.fromString(started.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1"));
	}

	@AfterEach
	@Transactional
	void cleanUp() {
		approvals.deleteAll();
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
	void requestsApprovesAndCreatesEvidence() throws Exception {
		String request = "{\"action\":\"Merge feature worktree\",\"requester\":\"test\",\"evidenceRefs\":\"diff-1,test-1\"}";
		HttpResponse<String> response = send("POST", "/api/workflows/" + workflowId + "/approvals",
				TOKEN, request);
		assertEquals(200, response.statusCode());
		assertTrue(response.body().contains("\"status\":\"PENDING\""));
		UUID approvalId = UUID.fromString(response.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1"));
		assertTrue(send("GET", "/api/approvals", TOKEN, null).body().contains(approvalId.toString()));

		HttpResponse<String> approved = send("POST", "/api/approvals/" + approvalId + "/approve", TOKEN,
				"{\"approver\":\"reviewer@example.com\",\"comments\":\"Evidence reviewed\"}");
		assertEquals(200, approved.statusCode());
		assertTrue(approved.body().contains("\"status\":\"APPROVED\""));
		assertTrue(send("GET", "/api/workflows/" + workflowId, TOKEN, null).body()
				.contains("\"status\":\"APPROVED\""));
		assertEquals(409, send("POST", "/api/approvals/" + approvalId + "/reject", TOKEN,
				"{\"approver\":\"second-reviewer\",\"comments\":\"Too late\"}").statusCode());
	}

	@Test
	void rejectsToControlledReworkAndPreventsDuplicatePendingAction() throws Exception {
		String request = "{\"action\":\"Apply database migration\",\"requester\":\"test\",\"evidenceRefs\":\"migration-1\"}";
		HttpResponse<String> first = send("POST", "/api/workflows/" + workflowId + "/approvals", TOKEN, request);
		assertEquals(200, first.statusCode());
		assertEquals(409, send("POST", "/api/workflows/" + workflowId + "/approvals", TOKEN, request).statusCode());
		UUID approvalId = UUID.fromString(first.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1"));

		HttpResponse<String> rejected = send("POST", "/api/approvals/" + approvalId + "/reject", TOKEN,
				"{\"approver\":\"database-owner\",\"comments\":\"Migration needs rollback plan\"}");
		assertEquals(200, rejected.statusCode());
		assertTrue(rejected.body().contains("\"status\":\"REJECTED\""));
		assertTrue(send("GET", "/api/workflows/" + workflowId, TOKEN, null).body()
				.contains("\"status\":\"REWORK\""));
		assertTrue(send("GET", "/api/workflows/" + workflowId + "/events", TOKEN, null).body()
				.contains("APPROVAL_REJECTED"));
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
