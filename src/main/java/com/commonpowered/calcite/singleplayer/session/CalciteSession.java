package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.host.HostControl;
import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import org.slf4j.Logger;

public final class CalciteSession {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final CalciteProcess process;
	private final HostControl host;
	private volatile boolean connected;

	public CalciteSession(final CalciteProcess process, final HostControl host) {
		this.process = process;
		this.host = host;
	}

	public CalciteProcess process() {
		return this.process;
	}

	public HostControl host() {
		return this.host;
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
			LOGGER.error("Could not close Calcite's input, ending it without a final save", e);
			this.process.destroy();
		}
	}
}
