package com.example.engineeringplatform.project;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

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
class ProjectApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@LocalServerPort
	private int port;

	@Autowired
	private ProjectRepository projects;

	@BeforeEach
	void clearProjects() {
		projects.deleteAll();
	}

	@Test
	void projectRoutesRequireValidToken() throws Exception {
		assertEquals(401, send("GET", "/api/projects", null, null).statusCode());
		assertEquals(401, send("GET", "/api/projects", "invalid-token", null).statusCode());
		assertEquals(401, send("POST", "/api/projects", null,
				"{\"name\":\"Demo\",\"repositoryLocation\":\"repo\",\"defaultBranch\":\"main\"}").statusCode());
		assertEquals(0, projects.count());
	}

	@Test
	void createsReadsAndListsProject() throws Exception {
		String json = """
				{"name":"Demo","repositoryLocation":"https://example.com/demo.git","defaultBranch":"main"}
				""";
		HttpResponse<String> created = send("POST", "/api/projects", TOKEN, json);
		assertEquals(201, created.statusCode());
		String location = created.headers().firstValue("location").orElseThrow();
		assertTrue(location.startsWith("/api/projects/"));
		HttpResponse<String> found = send("GET", location, TOKEN, null);
		assertEquals(200, found.statusCode());
		assertTrue(found.body().contains("\"name\":\"Demo\""));
		assertTrue(found.body().contains("\"repositoryLocation\":\"https://example.com/demo.git\""));

		HttpResponse<String> listed = send("GET", "/api/projects?page=0&size=10", TOKEN, null);
		assertEquals(200, listed.statusCode());
		assertTrue(listed.body().contains("\"totalElements\":1"));
		assertTrue(listed.body().contains("\"name\":\"Demo\""));
		assertEquals(404, send("GET", "/api/projects/00000000-0000-0000-0000-000000000001", TOKEN, null)
				.statusCode());
	}

	@Test
	void rejectsInvalidInputAndPagination() throws Exception {
		String json = """
				{"name":" ","repositoryLocation":"repo","defaultBranch":"main"}
				""";
		HttpResponse<String> rejected = send("POST", "/api/projects", TOKEN, json);
		assertEquals(400, rejected.statusCode());
		assertTrue(rejected.body().contains("\"fields\":[\"name\"]"));
		assertEquals(0, projects.count());
		assertEquals(400, send("GET", "/api/projects?page=-1", TOKEN, null).statusCode());
		assertEquals(400, send("GET", "/api/projects?size=101", TOKEN, null).statusCode());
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
