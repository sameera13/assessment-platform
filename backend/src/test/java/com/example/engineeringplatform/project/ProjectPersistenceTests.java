package com.example.engineeringplatform.project;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProjectPersistenceTests {

	@Autowired
	private ProjectRepository projects;

	@Autowired
	private EntityManager entityManager;

	@Test
	void savesAndReloadsProjectFromMigratedSchema() {
		Project project = new Project("Demo", "https://example.com/demo.git", "main");
		projects.saveAndFlush(project);
		entityManager.clear();

		Project stored = projects.findById(project.getId()).orElseThrow();
		assertEquals("Demo", stored.getName());
		assertEquals("https://example.com/demo.git", stored.getRepositoryLocation());
		assertEquals("main", stored.getDefaultBranch());
		assertNotNull(stored.getCreatedAt());
	}

	@Test
	void rejectsBlankProjectFields() {
		assertThrows(IllegalArgumentException.class, () -> new Project(" ", "repo", "main"));
		assertThrows(IllegalArgumentException.class, () -> new Project("Demo", " ", "main"));
		assertThrows(IllegalArgumentException.class, () -> new Project("Demo", "repo", " "));
	}
}
