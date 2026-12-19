package com.commonpowered.calcite.singleplayer.install;

public final class ManifestException extends Exception {
	private static final long serialVersionUID = 1L;

	public ManifestException(final String message) {
		super(message);
	}

	public ManifestException(final String message, final Throwable cause) {
		super(message, cause);
	}
}
