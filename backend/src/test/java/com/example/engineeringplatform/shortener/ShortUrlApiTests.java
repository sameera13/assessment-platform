package com.example.engineeringplatform.shortener;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;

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
class ShortUrlApiTests {

	private static final String TOKEN = "test-only-operator-token-0123456789";

	@LocalServerPort
	private int port;

	@Autowired
	private ShortUrlRepository urls;

	@Autowired
	private ClickEventRepository clicks;

	@BeforeEach
	void clearData() {
		clicks.deleteAll();
		urls.deleteAll();
	}

	@AfterEach
	void cleanUp() {
		clicks.deleteAll();
		urls.deleteAll();
	}

	@Test
	void createsRedirectsTracksAndDeactivatesLink() throws Exception {
		HttpResponse<String> created = send("POST", "/api/urls", TOKEN,
				"{\"originalUrl\":\"https://example.com/article\",\"customAlias\":\"article1\"}");
		assertEquals(201, created.statusCode());
		assertTrue(created.body().contains("\"shortCode\":\"article1\""));
		assertTrue(created.body().contains("\"active\":true"));

		HttpResponse<String> redirect = send("GET", "/article1", null, null,
				"Mozilla/5.0 Chrome/100.0 Windows");
		assertEquals(302, redirect.statusCode());
		assertEquals("https://example.com/article", redirect.headers().firstValue("location").orElseThrow());
		assertEquals(1, clicks.count());

		HttpResponse<String> analytics = send("GET", "/api/urls", TOKEN, null, null);
		assertEquals(200, analytics.statusCode());

		String id = created.body().replaceAll(".*\\\"id\\\"\\:\\\"([^\\\"]+)\\\".*", "$1");
		HttpResponse<String> report = send("GET", "/api/urls/" + id + "/analytics", TOKEN, null, null);
		assertEquals(200, report.statusCode());
		assertTrue(report.body().contains("\"totalClicks\":1"));

		assertEquals(204, send("DELETE", "/api/urls/" + id, TOKEN, null, null).statusCode());
		assertEquals(410, send("GET", "/article1", null, null, null).statusCode());
		assertEquals(1, clicks.count());
	}

	@Test
	void rejectsDuplicateAliasPastExpirationAndUnsafeUrl() throws Exception {
		assertEquals(201, send("POST", "/api/urls", TOKEN,
				"{\"originalUrl\":\"https://example.com\",\"customAlias\":\"same-code\"}")
				.statusCode());
		assertEquals(409, send("POST", "/api/urls", TOKEN,
				"{\"originalUrl\":\"https://example.org\",\"customAlias\":\"same-code\"}")
				.statusCode());
		assertEquals(400, send("POST", "/api/urls", TOKEN,
				"{\"originalUrl\":\"javascript:alert(1)\",\"customAlias\":\"unsafe1\"}")
				.statusCode());
		String past = Instant.now().minusSeconds(60).toString();
		assertEquals(400, send("POST", "/api/urls", TOKEN,
				"{\"originalUrl\":\"https://example.com\",\"customAlias\":\"expired1\",\"expiresAt\":\""
						+ past + "\"}").statusCode());
		assertEquals(401, send("GET", "/api/urls", null, null, null).statusCode());
	}

	private HttpResponse<String> send(String method, String path, String token, String body,
			String userAgent) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
		if (token != null) request.header("Authorization", "Bearer " + token);
		if (body != null) request.header("Content-Type", "application/json");
		if (userAgent != null) request.header("User-Agent", userAgent);
		request.method(method, body == null
				? HttpRequest.BodyPublishers.noBody()
				: HttpRequest.BodyPublishers.ofString(body));
		try (HttpClient client = HttpClient.newHttpClient()) {
			return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
		}
	}

	private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
		return send(method, path, token, body, null);
	}
}
