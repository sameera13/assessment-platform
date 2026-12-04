package com.example.engineeringplatform.agent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class OpenAICompatibleProvider implements LLMProvider {

	private final String apiKey;
	private final URI baseUrl;
	private final String model;
	private final ObjectMapper objectMapper;
	private final HttpClient httpClient;

	public OpenAICompatibleProvider(
			@Value("${app.llm.api-key:}") String apiKey,
			@Value("${app.llm.base-url:https://api.openai.com/v1}") String baseUrl,
			@Value("${app.llm.model:gpt-4.1-mini}") String model,
			ObjectMapper objectMapper) {
		this.apiKey = apiKey == null ? "" : apiKey.trim();
		this.baseUrl = URI.create(baseUrl.replaceAll("/+$", "") + "/chat/completions");
		this.model = model;
		this.objectMapper = objectMapper;
		this.httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.build();
	}

	@Override
	public String name() {
		return "openai-compatible";
	}

	@Override
	public LLMResponse generate(String systemPrompt, String userPrompt, String responseSchemaName) {
		if (apiKey.isBlank()) {
			throw new IllegalStateException("LLM_API_KEY is not configured");
		}
		try {
			String body = objectMapper.writeValueAsString(new ChatRequest(model,
					java.util.List.of(
							new ChatMessage("system", systemPrompt),
							new ChatMessage("user", userPrompt)),
					responseSchemaName == null ? null : new ResponseFormat("json_object"),
					1200));
			HttpRequest request = HttpRequest.newBuilder(baseUrl)
					.timeout(Duration.ofSeconds(60))
					.header("Authorization", "Bearer " + apiKey)
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body))
					.build();
			HttpResponse<String> response = httpClient.send(request,
					HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new IllegalStateException("LLM provider returned HTTP " + response.statusCode());
			}
			JsonNode root = objectMapper.readTree(response.body());
			String content = root.path("choices").path(0).path("message").path("content").asText();
			if (content.isBlank()) {
				throw new IllegalStateException("LLM provider returned empty content");
			}
			String returnedModel = root.path("model").asText(model);
			JsonNode finish = root.path("choices").path(0).path("finish_reason");
			return new LLMResponse(content, returnedModel,
					"length".equals(finish.asText()));
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("LLM provider request was interrupted", exception);
		} catch (Exception exception) {
			throw new IllegalStateException("LLM provider request failed: " + exception.getMessage(), exception);
		}
	}

	public ProviderHealth health() {
		return new ProviderHealth(name(), !apiKey.isBlank(),
				apiKey.isBlank() ? "NOT_CONFIGURED" : "CONFIGURED");
	}

	record ChatRequest(String model, java.util.List<ChatMessage> messages,
			ResponseFormat response_format, int max_tokens) {
	}

	record ChatMessage(String role, String content) {
	}

	record ResponseFormat(String type) {
	}
}
