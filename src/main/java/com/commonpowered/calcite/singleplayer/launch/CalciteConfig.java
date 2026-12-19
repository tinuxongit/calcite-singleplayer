package com.commonpowered.calcite.singleplayer.launch;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public record CalciteConfig(Path file, Optional<Path> executable, URI manifest) {
	public static final String FILE_NAME = "calcite-singleplayer.properties";
	private static final String EXECUTABLE_KEY = "executable";
	private static final String MANIFEST_KEY = "manifest";
	private static final URI DEFAULT_MANIFEST = URI.create("https://calcite.commonpowered.com/builds.json");
	private static final String DEFAULT_CONTENT = """
		# Path to a Calcite server program to run instead of the builds the mod downloads. Leave empty to download Calcite.
		executable=
		# Address of the list of Calcite builds to download from. Leave empty for calcite.commonpowered.com.
		manifest=
		""";

	public static CalciteConfig load(final Path configDirectory) throws LaunchException {
		Path file = configDirectory.resolve(FILE_NAME);
		Map<String, String> values;
		try {
			if (!Files.exists(file)) {
				Files.createDirectories(configDirectory);
				Files.writeString(file, DEFAULT_CONTENT, StandardCharsets.UTF_8);
			}
			values = parse(Files.readAllLines(file, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.config", List.of(file.toString(), String.valueOf(e.getMessage())), e);
		}
		return new CalciteConfig(file, executable(file, values.get(EXECUTABLE_KEY)), manifest(file, values.get(MANIFEST_KEY)));
	}

	private static Map<String, String> parse(final List<String> lines) {
		Map<String, String> values = new HashMap<>();
		for (String line : lines) {
			String trimmed = line.strip();
			int separator = trimmed.indexOf('=');
			if (trimmed.startsWith("#") || separator < 0) {
				continue;
			}
			String value = trimmed.substring(separator + 1).strip();
			if (!value.isEmpty()) {
				values.putIfAbsent(trimmed.substring(0, separator).strip(), value);
			}
		}
		return values;
	}

	private static Optional<Path> executable(final Path file, final @Nullable String value) throws LaunchException {
		if (value == null) {
			return Optional.empty();
		}
		try {
			return Optional.of(Path.of(value));
		} catch (InvalidPathException e) {
			throw new LaunchException("calcite.failed.config", List.of(file.toString(), String.valueOf(e.getMessage())), e);
		}
	}

	private static URI manifest(final Path file, final @Nullable String value) throws LaunchException {
		if (value == null) {
			return DEFAULT_MANIFEST;
		}
		try {
			URI uri = new URI(value);
			if (uri.isAbsolute() && ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))) {
				return uri;
			}
		} catch (URISyntaxException e) {
			throw new LaunchException("calcite.failed.config", List.of(file.toString(), String.valueOf(e.getMessage())), e);
		}
		throw new LaunchException("calcite.failed.config", List.of(file.toString(), MANIFEST_KEY + "=" + value));
	}
}
