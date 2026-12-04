package com.example.engineeringplatform.api;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class JacksonConfiguration {

	@Bean
	ObjectMapper objectMapper() {
		return JsonMapper.builder().build();
	}
}
