package com.commonpowered.calcite.singleplayer.host;

import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import java.util.Optional;
import net.minecraft.client.Minecraft;

public final class HostRules {
	private static final String OTHER_SERVER_TITLE = "title.multiplayer.other";
	private static final String SINGLEPLAYER_TITLE = "title.singleplayer";
	private static final String LAN_TITLE = "title.multiplayer.lan";

	private HostRules() {
	}

	public static boolean hosting() {
		return CalciteSessions.connected().isPresent();
	}

	public static boolean pause(final Minecraft minecraft, final boolean vanilla) {
		Optional<CalciteSession> session = CalciteSessions.connected();
		if (session.isEmpty()) {
			return vanilla;
		}
		HostControl host = session.get().host();
		boolean pause = minecraft.gui.isPausing() && !host.state().published();
		host.follow(pause, ClientOptions.of(minecraft.options));
		return pause;
	}

	public static boolean canPause(final boolean vanilla) {
		return vanilla || CalciteSessions.connected().map(session -> !session.host().state().published()).orElse(false);
	}

	public static boolean multiplayer(final boolean vanilla) {
		return CalciteSessions.connected().map(session -> session.host().state().published()).orElse(vanilla);
	}

	public static String titleKey(final String key) {
		if (!key.equals(OTHER_SERVER_TITLE)) {
			return key;
		}
		return CalciteSessions.connected().map(session -> session.host().state().published() ? LAN_TITLE : SINGLEPLAYER_TITLE).orElse(key);
	}
}
