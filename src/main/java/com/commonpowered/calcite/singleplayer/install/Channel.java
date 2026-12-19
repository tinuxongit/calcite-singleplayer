package com.commonpowered.calcite.singleplayer.install;

import java.util.Optional;

public enum Channel {
	RELEASE("Release"),
	BETA("Beta");

	private final String manifestName;

	Channel(final String manifestName) {
		this.manifestName = manifestName;
	}

	public String manifestName() {
		return this.manifestName;
	}

	public static Optional<Channel> fromManifest(final String name) {
		for (Channel channel : values()) {
			if (channel.manifestName.equals(name)) {
				return Optional.of(channel);
			}
		}
		return Optional.empty();
	}
}
