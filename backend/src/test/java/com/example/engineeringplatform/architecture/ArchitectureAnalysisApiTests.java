package com.example.engineeringplatform.architecture;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import com.example.engineeringplatform.repository.RepositoryAnalysisRepository;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementAnalysisRepository;
import com.example.engineeringplatform.requirement.analysis.RequirementClarificationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ArchitectureAnalysisApiTests {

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
	private ObjectMapper objectMapper;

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
				"@Entity public class Url {}");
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
	}

	@AfterEach
	void cleanUp() {
		architectureAnalyses.deleteAll();
		clarifications.deleteAll();
		requirementAnalyses.deleteAll();
		repositoryAnalyses.deleteAll();
		versions.deleteAll();
		requirements.deleteAll();
		projects.deleteById(projectId);
	}

	@Test
	void producesPersistedImpactAndArchitectureSummary() throws Exception {
		HttpResponse<String> response = send("POST", "/api/requirements/" + requirementId + "/architecture",
				TOKEN, null);
		assertEquals(200, response.statusCode());
		JsonNode body = objectMapper.readTree(response.body());
		assertEquals("ANALYZED", body.path("status").asText());
		JsonNode summary = body.path("summary");
		assertTrue(summary.path("impactedComponents").toString().contains("API/controller layer"));
		assertTrue(summary.path("impactedComponents").toString().contains("Persistence/domain model"));
		assertTrue(summary.path("impactedComponents").toString().contains("Existing test suite"));
		assertTrue(summary.path("architectureDecisions").isArray());
		assertTrue(summary.path("humanApprovalRequired").asBoolean());
		assertEquals(1, architectureAnalyses.count());

		assertEquals(200, send("GET", "/api/requirements/" + requirementId + "/architecture", TOKEN, null)
				.statusCode());
		assertEquals(1, architectureAnalyses.count());
	}

	@Test
	void pausesArchitectureForUnresolvedClarification() throws Exception {
		HttpResponse<String> submitted = send("POST", "/api/requirements", TOKEN,
				"{\"projectId\":\"" + projectId + "\",\"originalText\":\"Make URLs more secure\"}");
		UUID ambiguousId = UUID.fromString(submitted.headers().firstValue("location").orElseThrow()
				.substring(submitted.headers().firstValue("location").orElseThrow().lastIndexOf('/') + 1));
		assertEquals(200, send("POST", "/api/requirements/" + ambiguousId + "/analyze", TOKEN, null).statusCode());
		assertEquals(409, send("POST", "/api/requirements/" + ambiguousId + "/architecture", TOKEN, null)
				.statusCode());
		assertEquals(0, architectureAnalyses.count());
	}

	@Test
	void requiresKnownRequirementAndLatestRepositoryAnalysis() throws Exception {
		UUID unknown = UUID.fromString("00000000-0000-0000-0000-000000000001");
		assertEquals(404, send("POST", "/api/requirements/" + unknown + "/architecture", TOKEN, null).statusCode());
		assertEquals(401, send("POST", "/api/requirements/" + requirementId + "/architecture",
				null, null).statusCode());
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
