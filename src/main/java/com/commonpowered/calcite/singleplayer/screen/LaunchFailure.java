package com.commonpowered.calcite.singleplayer.screen;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public final class LaunchFailure {
	private static final Component TITLE = Component.translatable("calcite.failed");
	private static final Component STOPPED_TITLE = Component.translatable("calcite.stopped");

	private LaunchFailure() {
	}

	public static void show(final Minecraft minecraft, final LaunchException failure) {
		show(minecraft, Component.translatable(failure.translationKey(), failure.arguments().toArray()));
	}

	public static void show(final Minecraft minecraft, final Component message) {
		minecraft.gui.setScreen(screen(minecraft, TITLE, message));
	}

	public static Screen stopped(final Minecraft minecraft, final CalciteProcess process) {
		return screen(minecraft, STOPPED_TITLE, exitMessage(process));
	}

	public static Component exitMessage(final CalciteProcess process) {
		Optional<String> crashReport = process.crashReport().filter(path -> !path.isEmpty());
		if (crashReport.isPresent()) {
			return Component.translatable("calcite.failed.crashed", crashReport.get());
		}
		Component exited = Component.translatable("calcite.failed.exited", Integer.toString(process.exitCode()));
		return exited.copy().append("\n\n" + String.join("\n", process.recentMessages()));
	}

	private static Screen screen(final Minecraft minecraft, final Component title, final Component message) {
		return new AlertScreen(() -> minecraft.gui.setScreen(new SelectWorldScreen(new TitleScreen())), title, message);
	}
}
