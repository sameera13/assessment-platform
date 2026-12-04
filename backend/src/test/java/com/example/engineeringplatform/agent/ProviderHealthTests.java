package com.example.engineeringplatform.agent;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ProviderHealthTests {

	@Test
	void reportsMissingApiKeyWithoutCallingProvider() {
		ObjectMapper mapper = JsonMapper.builder().build();
		OpenAICompatibleProvider provider = new OpenAICompatibleProvider(
				"", "https://api.openai.com/v1", "test-model", mapper);

		ProviderHealth health = provider.health();

		assertEquals("openai-compatible", health.name());
		assertFalse(health.configured());
		assertEquals("NOT_CONFIGURED", health.status());
	}

	@Test
	void refusesGenerationWhenApiKeyIsMissing() {
		ObjectMapper mapper = JsonMapper.builder().build();
		OpenAICompatibleProvider provider = new OpenAICompatibleProvider(
				"", "https://api.openai.com/v1", "test-model", mapper);

		try {
			provider.generate("system", "user", "response");
			throw new AssertionError("Expected generation to fail");
		} catch (IllegalStateException exception) {
			assertEquals("LLM_API_KEY is not configured", exception.getMessage());
		}
	}
}
