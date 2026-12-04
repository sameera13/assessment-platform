package com.example.engineeringplatform.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
public class RepositoryScanner {

	private static final int MAX_FILES = 500;
	private static final int MAX_FILE_BYTES = 1_000_000;

	public ScanResult scan(String location) throws IOException {
		if (location.matches("(?i)^https?://.*")) {
			throw new IOException("Remote repository URLs are not supported in this read-only scan; register a local worktree.");
		}
		Path root;
		try {
			root = Path.of(location).toAbsolutePath().normalize();
		} catch (InvalidPathException exception) {
			throw new IOException("Repository location is not a valid local path: " + location, exception);
		}
		if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
			throw new IOException("Repository location is not a readable local directory: " + root);
		}

		LinkedHashMap<String, Integer> languages = new LinkedHashMap<>();
		LinkedHashSet<String> frameworks = new LinkedHashSet<>();
		LinkedHashSet<String> topLevel = new LinkedHashSet<>();
		ArrayList<String> likelyApis = new ArrayList<>();
		ArrayList<String> likelyModels = new ArrayList<>();
		ArrayList<String> likelyTests = new ArrayList<>();
		ArrayList<String> buildFiles = new ArrayList<>();
		ArrayList<String> risks = new ArrayList<>();
		ArrayList<String> relevantFiles = new ArrayList<>();
		int scanned = 0;

		try (Stream<Path> paths = Files.walk(root, 8)) {
			for (Path path : paths.filter(Files::isRegularFile).filter(p -> !isIgnored(root, p)).limit(MAX_FILES).toList()) {
				if (Files.isSymbolicLink(path)) continue;
				long size = Files.size(path);
				if (size > MAX_FILE_BYTES) continue;

				String relative = root.relativize(path).toString().replace('\\', '/');
				scanned++;
				identifyLanguage(relative, languages);
				String name = path.getFileName().toString();
				String fileText = "";
				if (name.toLowerCase(Locale.ROOT).endsWith(".java")) {
					fileText = Files.readString(path);
				}
				if (name.startsWith("pom.xml") || name.equals("build.gradle")
						|| name.equals("package.json") || name.equals("requirements.txt")) {
					buildFiles.add(relative);
				}
				if (name.matches("(?i).*controller.*\\.java|.*route.*\\.(js|ts)|.*api.*\\.(js|ts)")
						|| fileText.contains("@RestController") || fileText.contains("RouterFunction")) {
					likelyApis.add(relative);
					relevantFiles.add(relative);
				}
				if (name.matches("(?i).*model.*\\.java|.*entity.*\\.java|.*schema.*\\.(js|ts|py)")) {
					likelyModels.add(relative);
					relevantFiles.add(relative);
				}
				if (fileText.contains("@Entity") || fileText.contains("@Table")) {
					likelyModels.add(relative);
					relevantFiles.add(relative);
				}
				if (relative.contains("/test") || relative.contains("/tests/")
						|| name.matches("(?i).*test.*\\.(java|js|ts|py)")) {
					likelyTests.add(relative);
					relevantFiles.add(relative);
				}
				if (scanned <= 500) {
					String lowerRelative = relative.toLowerCase(Locale.ROOT);
					if (lowerRelative.endsWith("pom.xml")) frameworks.add("Maven/Spring");
					if (lowerRelative.endsWith("package.json")) frameworks.add("Node.js package");
					if (lowerRelative.endsWith("build.gradle")) frameworks.add("Gradle");
					if (lowerRelative.endsWith("docker-compose.yml")) frameworks.add("Docker Compose");
				}
			}
		}

		try (Stream<Path> entries = Files.list(root)) {
			entries.forEach(entry -> topLevel.add(root.relativize(entry).toString().replace('\\', '/')));
		}

		if (filesScannedLimitReached(root)) risks.add("Repository traversal stopped at the configured 500-file scan limit.");
		risks.add("Repository content is untrusted; no repository instruction was executed.");

		LinkedHashMap<String, Object> summary = new LinkedHashMap<>();
		summary.put("languages", languages);
		summary.put("frameworkHints", frameworks.stream().sorted().toList());
		summary.put("topLevelEntries", topLevel.stream().sorted().toList());
		summary.put("buildFiles", buildFiles.stream().sorted().toList());
		summary.put("likelyApis", likelyApis.stream().distinct().sorted().toList());
		summary.put("likelyModels", likelyModels.stream().distinct().sorted().toList());
		summary.put("likelyTests", likelyTests.stream().distinct().sorted().toList());
		summary.put("relevantFiles", relevantFiles.stream().distinct().limit(100).sorted().toList());
		summary.put("risks", risks);
		summary.put("traversalLimit", MAX_FILES);
		return new ScanResult(scanned, summary);
	}

	private boolean filesScannedLimitReached(Path root) throws IOException {
		try (Stream<Path> paths = Files.walk(root, 8)) {
			return paths.filter(Files::isRegularFile).filter(p -> !isIgnored(root, p)).count() > MAX_FILES;
		}
	}

	private boolean isIgnored(Path root, Path path) {
		String relative = root.relativize(path).toString().replace('\\', '/').toLowerCase(Locale.ROOT);
		return relative.startsWith(".git/") || relative.startsWith("node_modules/")
				|| relative.startsWith("target/") || relative.startsWith("build/")
				|| relative.contains("/.git/");
	}

	private void identifyLanguage(String relative, Map<String, Integer> languages) {
		String lower = relative.toLowerCase(Locale.ROOT);
		String language = null;
		if (lower.endsWith(".java")) language = "Java";
		else if (lower.endsWith(".kt")) language = "Kotlin";
		else if (lower.endsWith(".ts") || lower.endsWith(".tsx")) language = "TypeScript";
		else if (lower.endsWith(".js") || lower.endsWith(".jsx")) language = "JavaScript";
		else if (lower.endsWith(".py")) language = "Python";
		else if (lower.endsWith(".go")) language = "Go";
		else if (lower.endsWith(".cs")) language = "C#";
		else if (lower.endsWith(".sql")) language = "SQL";
		else if (lower.endsWith(".yaml") || lower.endsWith(".yml")) language = "YAML";
		else if (lower.endsWith(".md")) language = "Markdown";
		if (language != null) languages.merge(language, 1, Integer::sum);
	}

	public record ScanResult(int filesScanned, Map<String, Object> summary) {
	}
}
