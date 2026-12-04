package com.example.engineeringplatform.agent;

public interface LLMProvider {
	String name();

	LLMResponse generate(String systemPrompt, String userPrompt, String responseSchemaName);

	record LLMResponse(String content, String model, boolean truncated) {
	}
}
