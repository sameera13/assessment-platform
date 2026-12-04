package com.example.engineeringplatform.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
class SecurityConfiguration {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, OpaqueTokenIntrospector introspector) throws Exception {
		return http
				.cors(cors -> {})
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health").permitAll()
						.requestMatchers(org.springframework.http.HttpMethod.GET, "/r/**", "/{shortCode:[A-Za-z0-9_-]{3,64}}").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(oauth -> oauth.opaqueToken(opaque -> opaque.introspector(introspector)))
				.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.allowed-origins:http://127.0.0.1:3000,http://localhost:3000}") String origins) {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(List.of(origins.split(",")));
		configuration.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		configuration.setAllowCredentials(false);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	@Bean
	OpaqueTokenIntrospector operatorTokenIntrospector(@Value("${app.operator.token}") String token) {
		if (!token.matches("[A-Za-z0-9_-]{32,256}")) {
			throw new IllegalStateException("PLATFORM_API_TOKEN must be 32-256 URL-safe characters");
		}
		byte[] expected = token.getBytes(StandardCharsets.UTF_8);
		return supplied -> {
			if (!MessageDigest.isEqual(expected, supplied.getBytes(StandardCharsets.UTF_8))) {
				throw new BadOpaqueTokenException("Invalid token");
			}
			return new DefaultOAuth2AuthenticatedPrincipal("operator", Map.of("sub", "operator"), List.of());
		};
	}
}
