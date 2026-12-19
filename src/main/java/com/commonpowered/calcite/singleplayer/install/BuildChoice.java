package com.commonpowered.calcite.singleplayer.install;

import java.util.List;
import java.util.Optional;

public final class BuildChoice {
	private static final List<Channel> PREFERENCE = List.of(Channel.RELEASE, Channel.BETA);

	private BuildChoice() {
	}

	public static Optional<OfferedBuild> newest(final List<OfferedBuild> newestFirst, final String minecraft) {
		for (Channel channel : PREFERENCE) {
			for (OfferedBuild build : newestFirst) {
				if (build.minecraft().equals(minecraft) && build.channel() == channel) {
					return Optional.of(build);
				}
			}
		}
		return Optional.empty();
	}
}
