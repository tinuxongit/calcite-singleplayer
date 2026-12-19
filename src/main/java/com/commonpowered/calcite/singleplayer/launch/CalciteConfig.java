package com.commonpowered.calcite.singleplayer.launch;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public record CalciteConfig(Path file, Optional<Path> executable) {
	public static final String FILE_NAME = "calcite-singleplayer.properties";
	private static final String EXECUTABLE_KEY = "executable";
	private static final String DEFAULT_CONTENT = """
		# Path to the Calcite server program. Leave empty to use calcite-server next to the mod jar or on PATH.
		executable=
		""";

	public static CalciteConfig load(final Path configDirectory) throws LaunchException {
		Path file = configDirectory.resolve(FILE_NAME);
		try {
			if (!Files.exists(file)) {
				Files.createDirectories(configDirectory);
				Files.writeString(file, DEFAULT_CONTENT, StandardCharsets.UTF_8);
			}
			return new CalciteConfig(file, parseExecutable(Files.readAllLines(file, StandardCharsets.UTF_8)));
		} catch (IOException | InvalidPathException e) {
			throw new LaunchException("calcite.failed.config", List.of(file.toString(), String.valueOf(e.getMessage())), e);
		}
	}

	private static Optional<Path> parseExecutable(final List<String> lines) {
		for (String line : lines) {
			String trimmed = line.strip();
			if (trimmed.startsWith("#")) {
				continue;
			}
			int separator = trimmed.indexOf('=');
			if (separator >= 0 && trimmed.substring(0, separator).strip().equals(EXECUTABLE_KEY)) {
				String value = trimmed.substring(separator + 1).strip();
				return value.isEmpty() ? Optional.empty() : Optional.of(Path.of(value));
			}
		}
		return Optional.empty();
	}
}
