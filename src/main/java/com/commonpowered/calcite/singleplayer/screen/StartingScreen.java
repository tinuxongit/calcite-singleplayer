package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.launch.LoopbackPort;
import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import java.util.OptionalInt;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.QueryProperties;
import net.minecraft.network.chat.Component;

public final class StartingScreen extends Screen {
	private static final int LINE_HEIGHT = 12;
	private static final int TEXT_COLOR = -1;
	private final CalciteSession session;

	public StartingScreen(final CalciteSession session) {
		super(Component.translatable("calcite.starting"));
		this.session = session;
	}

	@Override
	public void tick() {
		CalciteProcess process = this.session.process();
		if (process.isReady()) {
			this.connect();
		} else if (!process.isAlive()) {
			CalciteSessions.end(this.session);
			Component exited = Component.translatable("calcite.failed.exited", Integer.toString(process.exitCode()));
			LaunchFailure.show(this.minecraft, exited.copy().append("\n\n" + String.join("\n", process.recentMessages())));
		}
	}

	private void connect() {
		String host = LoopbackPort.HOST;
		int port = this.session.port();
		ServerData server = new ServerData(this.session.levelName(), host + ":" + port, ServerData.Type.OTHER);
		server.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
		Screen afterSession = new StoppingScreen(this.session, new TitleScreen());
		ConnectScreen.startConnecting(afterSession, this.minecraft, new ServerAddress(host, port, QueryProperties.EMPTY), server, false, null);
		this.session.markConnected();
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int centerY = this.height / 2;
		graphics.centeredText(this.font, this.title, this.width / 2, centerY - LINE_HEIGHT, TEXT_COLOR);
		OptionalInt progress = this.session.process().spawnProgress();
		if (progress.isPresent()) {
			graphics.centeredText(this.font, progress.getAsInt() + "%", this.width / 2, centerY + LINE_HEIGHT, TEXT_COLOR);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
