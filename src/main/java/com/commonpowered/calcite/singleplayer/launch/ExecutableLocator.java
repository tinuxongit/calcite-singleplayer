package com.commonpowered.calcite.singleplayer.launch;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class ExecutableLocator {
	private static final String BASE_NAME = "calcite-server";

	private ExecutableLocator() {
	}

	public static Path locate(final CalciteConfig config, final Path modDirectory) throws LaunchException {
		Optional<Path> configured = config.executable();
		if (configured.isPresent()) {
			if (Files.isRegularFile(configured.get())) {
				return configured.get();
			}
			throw new LaunchException("calcite.failed.configured", List.of(config.file().toString(), configured.get().toString()));
		}
		List<String> names = candidateNames();
		Optional<Path> found = findIn(modDirectory, names);
		if (found.isPresent()) {
			return found.get();
		}
		String path = System.getenv("PATH");
		if (path != null) {
			for (String entry : path.split(File.pathSeparator)) {
				Optional<Path> onPath = pathEntry(entry).flatMap(directory -> findIn(directory, names));
				if (onPath.isPresent()) {
					return onPath.get();
				}
			}
		}
		throw new LaunchException("calcite.failed.missing", List.of(config.file().toString()));
	}

	private static Optional<Path> pathEntry(final String entry) {
		if (entry.isBlank()) {
			return Optional.empty();
		}
		try {
			return Optional.of(Path.of(entry.strip()));
		} catch (InvalidPathException e) {
			return Optional.empty();
		}
	}

	private static Optional<Path> findIn(final Path directory, final List<String> names) {
		for (String name : names) {
			Path candidate = directory.resolve(name);
			if (Files.isRegularFile(candidate)) {
				return Optional.of(candidate);
			}
		}
		return Optional.empty();
	}

	private static List<String> candidateNames() {
		String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
		String arch = switch (System.getProperty("os.arch").toLowerCase(Locale.ROOT)) {
			case "amd64", "x86_64" -> "x86_64";
			case "aarch64", "arm64" -> "aarch64";
			default -> "";
		};
		List<String> names = new ArrayList<>();
		if (os.startsWith("windows")) {
			names.add(BASE_NAME + ".exe");
			if (!arch.isEmpty()) {
				names.add(BASE_NAME + "-windows-" + arch + ".exe");
			}
		} else {
			names.add(BASE_NAME);
			if (os.startsWith("linux") && !arch.isEmpty()) {
				names.add(BASE_NAME + "-linux-" + arch);
			}
		}
		return names;
	}
}
