package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import com.mojang.blaze3d.platform.SDLEventHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;

public final class SavingWait {
	private SavingWait() {
	}

	public static Screen awaitStop(final Minecraft minecraft, final SDLEventHandler events, final Screen next) {
		Optional<CalciteSession> connected = CalciteSessions.connected();
		if (connected.isEmpty()) {
			return next;
		}
		CalciteSession session = connected.get();
		CalciteProcess process = session.process();
		boolean endedByItself = !process.isAlive() && !process.stopRequested();
		session.requestStop();
		minecraft.gui.setScreen(new GenericMessageScreen(Gui.SAVING_LEVEL));
		while (process.isAlive()) {
			RenderSystem.pumpEvents(events);
			minecraft.renderFrame(false);
		}
		CalciteSessions.end(session);
		return endedByItself ? LaunchFailure.stopped(minecraft, process) : next;
	}
}
