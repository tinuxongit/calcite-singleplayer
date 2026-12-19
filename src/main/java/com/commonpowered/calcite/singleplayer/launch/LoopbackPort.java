package com.commonpowered.calcite.singleplayer.launch;

import java.net.InetAddress;
import java.net.UnknownHostException;

public final class LoopbackPort {
	private LoopbackPort() {
	}

	public static InetAddress address() throws UnknownHostException {
		return InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
	}
}
