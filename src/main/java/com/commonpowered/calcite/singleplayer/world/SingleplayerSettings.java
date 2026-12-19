package com.commonpowered.calcite.singleplayer.world;

import com.commonpowered.calcite.singleplayer.launch.ServerSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.level.storage.WorldData;

public final class SingleplayerSettings {
	private static final int MIN_DISTANCE = 2;
	private static final double PERCENT = 100.0;

	private SingleplayerSettings() {
	}

	public static ServerSettings of(final Minecraft minecraft, final WorldData worldData) {
		Options options = minecraft.options;
		String playerName = minecraft.getUser().getName();
		return new ServerSettings(
			playerName,
			playerName + " - " + worldData.getLevelName(),
			worldData.getGameType().getName(),
			worldData.getDifficulty().getSerializedName(),
			worldData.isHardcore(),
			worldData.isAllowCommands(),
			Math.max(MIN_DISTANCE, options.renderDistance().get()),
			Math.max(MIN_DISTANCE, options.simulationDistance().get()),
			(int)Math.round(options.entityDistanceScaling().get() * PERCENT),
			options.syncWrites
		);
	}
}
