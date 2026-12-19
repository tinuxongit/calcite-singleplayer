package com.commonpowered.calcite.singleplayer.launch;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.UnknownHostException;
import java.util.List;

public final class LoopbackPort {
	public static final String HOST = "127.0.0.1";

	private LoopbackPort() {
	}

	public static InetAddress address() throws UnknownHostException {
		return InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
	}

	public static int findFree() throws LaunchException {
		try (ServerSocket socket = new ServerSocket(0, 0, address())) {
			return socket.getLocalPort();
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.port", List.of(String.valueOf(e.getMessage())), e);
		}
	}
}
