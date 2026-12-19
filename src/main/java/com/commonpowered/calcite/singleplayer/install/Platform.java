package com.commonpowered.calcite.singleplayer.install;

import java.util.Locale;
import java.util.Optional;

public final class Platform {
	private static final String WINDOWS = "windows";
	private static final String LINUX = "linux";

	private Platform() {
	}

	public static Optional<String> currentTarget() {
		Optional<String> os = os();
		Optional<String> arch = arch();
		if (os.isEmpty() || arch.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(os.get() + "-" + arch.get());
	}

	public static String describe() {
		return System.getProperty("os.name") + " " + System.getProperty("os.arch");
	}

	public static String executableName(final String target) {
		return target.startsWith(WINDOWS + "-") ? "calcite-server.exe" : "calcite-server";
	}

	private static Optional<String> os() {
		String name = System.getProperty("os.name").toLowerCase(Locale.ROOT);
		if (name.startsWith(WINDOWS)) {
			return Optional.of(WINDOWS);
		}
		if (name.startsWith(LINUX)) {
			return Optional.of(LINUX);
		}
		return Optional.empty();
	}

	private static Optional<String> arch() {
		return switch (System.getProperty("os.arch").toLowerCase(Locale.ROOT)) {
			case "amd64", "x86_64" -> Optional.of("x86_64");
			case "aarch64", "arm64" -> Optional.of("aarch64");
			default -> Optional.empty();
		};
	}
}
