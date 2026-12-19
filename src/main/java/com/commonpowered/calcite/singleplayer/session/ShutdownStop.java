package com.commonpowered.calcite.singleplayer.session;

import com.mojang.logging.LogUtils;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;

public final class ShutdownStop {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Duration SAVE_TIMEOUT = Duration.ofMinutes(1);

	private ShutdownStop() {
	}

	public static void run() {
		Optional<CalciteSession> current = CalciteSessions.current();
		if (current.isEmpty() || !current.get().process().isAlive()) {
			return;
		}
		CalciteSession session = current.get();
		session.requestStop();
		try {
			if (!session.process().waitForExit(SAVE_TIMEOUT)) {
				LOGGER.error("Calcite did not stop within {} seconds of the game closing; it keeps running", SAVE_TIMEOUT.toSeconds());
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			LOGGER.error("Interrupted while waiting for Calcite to stop", e);
		}
		CalciteSessions.end(session);
	}
}
