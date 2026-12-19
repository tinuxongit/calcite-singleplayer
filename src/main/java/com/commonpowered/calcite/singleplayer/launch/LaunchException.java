package com.commonpowered.calcite.singleplayer.launch;

import java.util.List;

public final class LaunchException extends Exception {
	private static final long serialVersionUID = 1L;
	private final String translationKey;
	private final String[] arguments;

	public LaunchException(final String translationKey, final List<String> arguments, final Throwable cause) {
		super(translationKey + " " + arguments, cause);
		this.translationKey = translationKey;
		this.arguments = arguments.toArray(String[]::new);
	}

	public LaunchException(final String translationKey, final List<String> arguments) {
		super(translationKey + " " + arguments);
		this.translationKey = translationKey;
		this.arguments = arguments.toArray(String[]::new);
	}

	public String translationKey() {
		return this.translationKey;
	}

	public List<String> arguments() {
		return List.of(this.arguments);
	}
}
