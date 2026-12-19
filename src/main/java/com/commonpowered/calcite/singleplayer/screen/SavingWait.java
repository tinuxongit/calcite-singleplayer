package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import com.mojang.blaze3d.platform.SDLEventHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.GenericMessageScreen;

public final class SavingWait {
	private SavingWait() {
	}

	public static void awaitStop(final Minecraft minecraft, final SDLEventHandler events) {
		Optional<CalciteSession> connected = CalciteSessions.connected();
		if (connected.isEmpty()) {
			return;
		}
		CalciteSession session = connected.get();
		session.requestStop();
		minecraft.gui.setScreen(new GenericMessageScreen(Gui.SAVING_LEVEL));
		while (session.process().isAlive()) {
			RenderSystem.pumpEvents(events);
			minecraft.renderFrame(false);
		}
		CalciteSessions.end(session);
	}
}
