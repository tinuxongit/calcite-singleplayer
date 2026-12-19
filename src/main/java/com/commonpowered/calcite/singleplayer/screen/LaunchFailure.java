package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public final class LaunchFailure {
	private static final Component TITLE = Component.translatable("calcite.failed");

	private LaunchFailure() {
	}

	public static void show(final Minecraft minecraft, final LaunchException failure) {
		show(minecraft, Component.translatable(failure.translationKey(), failure.arguments().toArray()));
	}

	public static void show(final Minecraft minecraft, final Component message) {
		minecraft.gui.setScreen(new AlertScreen(() -> minecraft.gui.setScreen(new SelectWorldScreen(new TitleScreen())), TITLE, message));
	}
}
