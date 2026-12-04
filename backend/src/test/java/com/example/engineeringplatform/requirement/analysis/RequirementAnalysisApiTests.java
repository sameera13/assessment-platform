package com.example.engineeringplatform.requirement.analysis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
import com.example.engineeringplatform.requirement.RequirementRepository;
import com.example.engineeringplatform.requirement.RequirementVersionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class RequirementAnalysisApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@LocalServerPort
	private int port;

	@Autowired
	private ProjectRepository projects;

	@Autowired
	private RequirementRepository requirements;

	@Autowired
	private RequirementVersionRepository versions;

	@Autowired
	private RequirementAnalysisRepository analyses;

	@Autowired
	private RequirementClarificationRepository clarifications;

	@Autowired
	private ObjectMapper objectMapper;

	private UUID projectId;
	private UUID requirementId;

	@BeforeEach
	void createRequirement() throws Exception {
		projectId = projects.saveAndFlush(new Project("Demo", "repo", "main")).getId();
		String body = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Build a URL shortener\"}";
		HttpResponse<String> created = send("POST", "/api/requirements", TOKEN, body);
		assertEquals(201, created.statusCode());
		String location = created.headers().firstValue("location").orElseThrow();
		requirementId = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
	}

	@AfterEach
	void cleanUp() {
		clarifications.deleteAll();
		analyses.deleteAll();
		versions.deleteAll();
		requirements.deleteAll();
		projects.deleteById(projectId);
	}

	@Test
	void analyzesRequirementIntoStructuredClearResult() throws Exception {
		HttpResponse<String> response = send("POST", "/api/requirements/" + requirementId + "/analyze", TOKEN, null);
		assertEquals(200, response.statusCode());
		JsonNode body = objectMapper.readTree(response.body());
		assertEquals("ENHANCEMENT", body.path("category").asText());
		assertEquals("ANALYZED", body.path("status").asText());
		assertTrue(body.path("normalized").path("acceptanceCriteria").isArray(),
				() -> "Unexpected response: " + response.body());
		assertTrue(body.path("normalized").path("functionalRequirements").isArray(),
				() -> "Unexpected response: " + response.body());

		HttpResponse<String> repeat = send("POST", "/api/requirements/" + requirementId + "/analyze", TOKEN, null);
		assertEquals(200, repeat.statusCode());
		assertEquals(1, analyses.count());
		assertEquals(200, send("GET", "/api/requirements/" + requirementId + "/analysis", TOKEN, null).statusCode());
	}

	@Test
	void identifiesAmbiguityWithoutMakingAProtocolAssumption() throws Exception {
		String newBody = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Make shortened URLs more secure\"}";
		HttpResponse<String> created = send("POST", "/api/requirements", TOKEN, newBody);
		UUID id = UUID.fromString(created.headers().firstValue("location").orElseThrow()
				.substring(created.headers().firstValue("location").orElseThrow().lastIndexOf('/') + 1));
		HttpResponse<String> response = send("POST", "/api/requirements/" + id + "/analyze", TOKEN, null);
		assertEquals(200, response.statusCode());
		JsonNode body = objectMapper.readTree(response.body());
		assertEquals("AWAITING_CLARIFICATION", body.path("status").asText(),
				() -> "Unexpected response: " + response.body());
		JsonNode ambiguities = body.path("normalized").path("ambiguities");
		assertTrue(ambiguities.isArray());
		assertTrue(ambiguities.toString().contains("Which security improvements"),
				() -> "Unexpected response: " + response.body());
		assertEquals(401, send("POST", "/api/requirements/" + id + "/analyze", null, null).statusCode());
	}

	@Test
	void rejectsUnknownRequirementAndMissingAnalysis() throws Exception {
		UUID unknown = UUID.fromString("00000000-0000-0000-0000-000000000001");
		assertEquals(404, send("POST", "/api/requirements/" + unknown + "/analyze", TOKEN, null).statusCode());
		assertEquals(404, send("GET", "/api/requirements/" + requirementId + "/analysis", TOKEN, null).statusCode());
	}

	@Test
	void clarificationCreatesVersionAndReanalyzesWithNoUnresolvedSecurityAmbiguity() throws Exception {
		String newBody = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Make shortened URLs more secure\"}";
		HttpResponse<String> created = send("POST", "/api/requirements", TOKEN, newBody);
		String location = created.headers().firstValue("location").orElseThrow();
		UUID id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1));
		assertTrue(send("POST", "/api/requirements/" + id + "/analyze", TOKEN, null).body()
				.contains("\"AWAITING_CLARIFICATION\""));

		String clarification = "{\"answers\":{\"security-control\":\"authentication and rate limiting\"}}";
		HttpResponse<String> clarified = send("POST", "/api/requirements/" + id + "/clarify",
				TOKEN, clarification);
		assertEquals(200, clarified.statusCode());
		JsonNode body = objectMapper.readTree(clarified.body());
		assertEquals("ANALYZED", body.path("status").asText());
		assertEquals(0, body.path("normalized").path("ambiguities").size());
		assertTrue(send("GET", location + "/versions", TOKEN, null).body()
				.contains("\"totalElements\":2"));
		assertEquals(1, clarifications.count());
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
