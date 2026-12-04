package com.example.engineeringplatform.agent;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class ProviderController {

	private final OpenAICompatibleProvider provider;

	public ProviderController(OpenAICompatibleProvider provider) {
		this.provider = provider;
	}

	@GetMapping("/provider")
	public ProviderHealth provider() {
		return provider.health();
	}
}
