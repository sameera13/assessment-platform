package com.example.engineeringplatform.repository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.example.engineeringplatform.project.Project;
import com.example.engineeringplatform.project.ProjectRepository;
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
class RepositoryAnalysisApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@TempDir
	Path repository;

	@LocalServerPort
	private int port;

	@Autowired
	private ProjectRepository projects;

	@Autowired
	private RepositoryAnalysisRepository analyses;

	@Autowired
	private ObjectMapper objectMapper;

	private UUID projectId;

	@BeforeEach
	void createProject() throws Exception {
		Files.createDirectories(repository.resolve("src/main/java/com/example"));
		Files.createDirectories(repository.resolve("src/test/java/com/example"));
		Files.writeString(repository.resolve("pom.xml"),
				"<project><dependencies><dependency><artifactId>spring-boot-starter-webmvc</artifactId></dependency></dependencies></project>");
		Files.writeString(repository.resolve("src/main/java/com/example/UrlController.java"),
				"@RestController public class UrlController {}");
		Files.writeString(repository.resolve("src/main/java/com/example/Url.java"),
			 "@Entity public class Url {}");
		Files.writeString(repository.resolve("src/test/java/com/example/UrlControllerTest.java"),
				"public class UrlControllerTest {}");
		projectId = projects.saveAndFlush(new Project("Demo", repository.toString(), "main")).getId();
	}

	@AfterEach
	void cleanUp() {
		analyses.deleteAll();
		projects.deleteById(projectId);
	}

	@Test
	void analyzesLocalRepositoryWithoutExecutingIt() throws Exception {
		HttpResponse<String> response = send("POST", "/api/projects/" + projectId + "/analyze", TOKEN, null);
		assertEquals(200, response.statusCode());
		JsonNode body = objectMapper.readTree(response.body());
		assertEquals("ANALYZED", body.path("status").asText());
		assertTrue(body.path("filesScanned").asInt() >= 4);
		JsonNode summary = body.path("summary");
		assertTrue(summary.path("languages").path("Java").asInt() >= 3);
		assertTrue(summary.path("likelyApis").toString().contains("UrlController.java"));
		assertTrue(summary.path("likelyModels").toString().contains("Url.java"));
		assertTrue(summary.path("likelyTests").toString().contains("UrlControllerTest.java"));
		assertTrue(summary.path("risks").toString().contains("Repository content is untrusted"));

		assertEquals(200, send("GET", "/api/projects/" + projectId + "/repository-analysis", TOKEN, null).statusCode());
		assertEquals(1, analyses.count());
	}

	@Test
	void rejectsMissingAndUnsupportedRepositories() throws Exception {
		UUID unknown = UUID.fromString("00000000-0000-0000-0000-000000000001");
		assertEquals(404, send("POST", "/api/projects/" + unknown + "/analyze", TOKEN, null).statusCode());

		Project remote = projects.saveAndFlush(new Project("Remote",
				"https://example.com/repo.git", "main"));
		assertEquals(422, send("POST", "/api/projects/" + remote.getId() + "/analyze", TOKEN, null).statusCode());
		projects.deleteById(remote.getId());
		assertEquals(401, send("POST", "/api/projects/" + projectId + "/analyze", null, null).statusCode());
	}

	private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
		if (token != null) {
			request.header("Authorization", "Bearer " + token);
		}
		request.method(method, body == null
				? HttpRequest.BodyPublishers.noBody()
				: HttpRequest.BodyPublishers.ofString(body));
		try (HttpClient client = HttpClient.newHttpClient()) {
			return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
		}
	}
}
