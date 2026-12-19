package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import org.slf4j.Logger;

public final class CalciteSession {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final CalciteProcess process;
	private final int port;
	private final String levelName;
	private volatile boolean connected;

	public CalciteSession(final CalciteProcess process, final int port, final String levelName) {
		this.process = process;
		this.port = port;
		this.levelName = levelName;
	}

	public CalciteProcess process() {
		return this.process;
	}

	public int port() {
		return this.port;
	}

	public String levelName() {
		return this.levelName;
	}

	public boolean isConnected() {
		return this.connected;
	}

	public void markConnected() {
		this.connected = true;
	}

	public void requestStop() {
		try {
			this.process.requestStop();
		} catch (IOException e) {
			LOGGER.error("Could not send stop to Calcite, ending it without a final save", e);
			this.process.destroy();
		}
	}
}
