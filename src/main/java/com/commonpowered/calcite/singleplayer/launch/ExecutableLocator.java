package com.commonpowered.calcite.singleplayer.launch;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public final class ExecutableLocator {
	private ExecutableLocator() {
	}

	public static Optional<Path> configured(final CalciteConfig config) throws LaunchException {
		Optional<Path> configured = config.executable();
		if (configured.isPresent() && !Files.isRegularFile(configured.get())) {
			throw new LaunchException("calcite.failed.configured", List.of(config.file().toString(), configured.get().toString()));
		}
		return configured;
	}
}
