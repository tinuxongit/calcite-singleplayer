package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import com.commonpowered.calcite.singleplayer.session.OwnerJoin;
import java.util.OptionalInt;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

public final class CalciteLoadingScreen extends LevelLoadingScreen {
	private final CalciteSession session;
	private final OwnerJoin join;

	public CalciteLoadingScreen(final CalciteSession session, final OwnerJoin join) {
		super(join.loadTracker(), LevelLoadingScreen.Reason.OTHER);
		this.session = session;
		this.join = join;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.session.isConnected()) {
			return;
		}
		CalciteProcess process = this.session.process();
		OptionalInt port = process.readyPort();
		if (port.isPresent()) {
			this.join.connect(this.minecraft, this.session, port.getAsInt());
		} else if (!process.isAlive()) {
			CalciteSessions.end(this.session);
			LaunchFailure.show(this.minecraft, LaunchFailure.exitMessage(process));
		}
	}
}
