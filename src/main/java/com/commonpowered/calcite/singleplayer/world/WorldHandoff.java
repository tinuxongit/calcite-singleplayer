package com.commonpowered.calcite.singleplayer.world;

import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import com.mojang.datafixers.DataFixer;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.WorldData;

public final class WorldHandoff {
	private WorldHandoff() {
	}

	public static void writeAndRelease(
		final LevelStorageSource.LevelStorageAccess access,
		final WorldStem worldStem,
		final Optional<GameRules> gameRules,
		final boolean newWorld,
		final DataFixer fixerUpper
	) throws LaunchException {
		try {
			WorldData worldData = worldStem.worldDataAndGenSettings().data();
			access.saveDataTag(worldData);
			if (newWorld) {
				writeNewWorldSavedData(access, worldStem, worldData, gameRules, fixerUpper);
			}
		} finally {
			worldStem.close();
			release(access);
		}
	}

	private static void writeNewWorldSavedData(
		final LevelStorageSource.LevelStorageAccess access,
		final WorldStem worldStem,
		final WorldData worldData,
		final Optional<GameRules> gameRules,
		final DataFixer fixerUpper
	) {
		try (SavedDataStorage storage = new SavedDataStorage(access.getLevelPath(LevelResource.DATA), fixerUpper, worldStem.registries().compositeAccess())) {
			storage.set(WorldGenSettings.TYPE, worldStem.worldDataAndGenSettings().genSettings());
			GameRules rules = new GameRules(worldData.enabledFeatures(), storage.computeIfAbsent(GameRuleMap.TYPE));
			gameRules.ifPresent(chosen -> rules.setAll(chosen, null));
		}
	}

	private static void release(final LevelStorageSource.LevelStorageAccess access) throws LaunchException {
		try {
			access.close();
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.world", List.of(String.valueOf(e.getMessage())), e);
		}
	}
}
