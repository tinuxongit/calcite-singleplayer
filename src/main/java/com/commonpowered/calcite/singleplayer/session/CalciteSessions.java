package com.commonpowered.calcite.singleplayer.session;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

public final class CalciteSessions {
	private static volatile @Nullable CalciteSession current;

	private CalciteSessions() {
	}

	public static void begin(final CalciteSession session) {
		current = session;
	}

	public static Optional<CalciteSession> current() {
		return Optional.ofNullable(current);
	}

	public static Optional<CalciteSession> connected() {
		return current().filter(CalciteSession::isConnected);
	}

	public static void end(final CalciteSession session) {
		if (current == session) {
			current = null;
		}
	}
}
