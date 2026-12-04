package com.example.engineeringplatform.requirement;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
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
class RequirementApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@LocalServerPort
	private int port;

	@Autowired
	private ProjectRepository projects;

	@Autowired
	private RequirementRepository requirements;

	@Autowired
	private RequirementVersionRepository versions;

	private UUID projectId;

	@BeforeEach
	void createProject() {
		projectId = projects.saveAndFlush(new Project("Demo", "repo", "main")).getId();
	}

	@AfterEach
	void cleanUp() {
		versions.deleteAll();
		requirements.deleteAll();
		projects.deleteById(projectId);
	}

	@Test
	void submissionPreservesOriginalTextAndCreatesInitialVersion() throws Exception {
		String body = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"  Build a shortener.  \"}";
		HttpResponse<String> created = send("POST", "/api/requirements", TOKEN, body);
		assertEquals(201, created.statusCode());
		String location = created.headers().firstValue("location").orElseThrow();
		assertTrue(created.body().contains("\"status\":\"SUBMITTED\""));
		HttpResponse<String> found = send("GET", location, TOKEN, null);
		assertEquals(200, found.statusCode());
		assertTrue(found.body().contains("\"originalText\":\"  Build a shortener.  \""));
		HttpResponse<String> history = send("GET", location + "/versions", TOKEN, null);
		assertEquals(200, history.statusCode());
		assertTrue(history.body().contains("\"versionNumber\":1"));
		assertTrue(history.body().contains("\"inputText\":\"  Build a shortener.  \""));
		assertTrue(history.body().contains("\"totalElements\":1"));
	}

	@Test
	void rejectsMissingProjectInvalidTextAndUnauthorizedRequests() throws Exception {
		String validBody = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Build a shortener\"}";
		assertEquals(401, send("POST", "/api/requirements", null, validBody).statusCode());
		String missingProject = "{\"projectId\":\"00000000-0000-0000-0000-000000000001\","
				+ "\"originalText\":\"Build a shortener\"}";
		assertEquals(404, send("POST", "/api/requirements", TOKEN, missingProject).statusCode());
		String blankText = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"  \"}";
		assertEquals(400, send("POST", "/api/requirements", TOKEN, blankText).statusCode());
		assertEquals(0, requirements.count());
		assertEquals(0, versions.count());
		assertEquals(404, send("GET",
				"/api/requirements/00000000-0000-0000-0000-000000000001/versions", TOKEN, null).statusCode());
	}

	@Test
	void revisionPreservesOriginalAndRejectsStaleUpdates() throws Exception {
		String original = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Build a shortener\"}";
		String location = send("POST", "/api/requirements", TOKEN, original)
				.headers().firstValue("location").orElseThrow();
		String revision = "{\"expectedVersion\":1,\"inputText\":\"Add analytics\",\"changeReason\":\"Clarification\"}";
		HttpResponse<String> created = send("POST", location + "/versions", TOKEN, revision);
		assertEquals(201, created.statusCode());
		String versionLocation = created.headers().firstValue("location").orElseThrow();
		assertEquals(location + "/versions/2", versionLocation);
		HttpResponse<String> version = send("GET", versionLocation, TOKEN, null);
		assertEquals(200, version.statusCode());
		assertTrue(version.body().contains("\"inputText\":\"Add analytics\""));
		assertTrue(version.body().contains("\"changeReason\":\"Clarification\""));
		assertTrue(send("GET", location, TOKEN, null).body().contains("\"originalText\":\"Build a shortener\""));
		assertEquals(409, send("POST", location + "/versions", TOKEN, revision).statusCode());
		assertEquals(2, versions.count());
		assertEquals(400, send("POST", location + "/versions", TOKEN,
				"{\"expectedVersion\":2,\"inputText\":\"Revised\",\"changeReason\":\" \"}").statusCode());
		assertEquals(404, send("GET", location + "/versions/3", TOKEN, null).statusCode());
	}

	@Test
	void concurrentRevisionsOfSameVersionDoNotOverwrite() throws Exception {
		String original = "{\"projectId\":\"" + projectId + "\",\"originalText\":\"Build a shortener\"}";
		String location = send("POST", "/api/requirements", TOKEN, original)
				.headers().firstValue("location").orElseThrow();
		String revision = "{\"expectedVersion\":1,\"inputText\":\"Add analytics\",\"changeReason\":\"Clarification\"}";
		CountDownLatch start = new CountDownLatch(1);
		try (var executor = Executors.newFixedThreadPool(2)) {
			var first = executor.submit(() -> {
				start.await();
				return send("POST", location + "/versions", TOKEN, revision).statusCode();
			});
			var second = executor.submit(() -> {
				start.await();
				return send("POST", location + "/versions", TOKEN, revision).statusCode();
			});
			start.countDown();
			List<Integer> statuses = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS))
					.stream().sorted().toList();
			assertEquals(List.of(201, 409), statuses);
		}
		assertEquals(2, versions.count());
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
