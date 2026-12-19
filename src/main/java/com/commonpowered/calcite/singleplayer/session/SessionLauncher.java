package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.launch.CalciteConfig;
import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.launch.ExecutableLocator;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import com.commonpowered.calcite.singleplayer.launch.LoopbackPort;
import com.commonpowered.calcite.singleplayer.launch.ServerFiles;
import com.commonpowered.calcite.singleplayer.launch.ServerSettings;
import com.commonpowered.calcite.singleplayer.screen.LaunchFailure;
import com.commonpowered.calcite.singleplayer.screen.StartingScreen;
import com.commonpowered.calcite.singleplayer.world.SingleplayerSettings;
import com.commonpowered.calcite.singleplayer.world.WorldHandoff;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import org.slf4j.Logger;

public final class SessionLauncher {
	private static final Logger CALCITE_OUTPUT = LogUtils.getLogger();
	private static final String RUNTIME_DIRECTORY = "calcite";

	private SessionLauncher() {
	}

	public static void launch(
		final Minecraft minecraft,
		final LevelStorageSource.LevelStorageAccess access,
		final WorldStem worldStem,
		final Optional<GameRules> gameRules,
		final boolean newWorld,
		final Path modDirectory
	) {
		minecraft.disconnectWithProgressScreen();
		WorldData worldData = worldStem.worldDataAndGenSettings().data();
		String levelId = access.getLevelId();
		String levelName = worldData.getLevelName();
		ServerSettings settings = SingleplayerSettings.of(minecraft, worldData);
		try {
			WorldHandoff.writeAndRelease(access, worldStem, gameRules, newWorld, minecraft.getFixerUpper());
			FabricLoader loader = FabricLoader.getInstance();
			Path executable = ExecutableLocator.locate(CalciteConfig.load(loader.getConfigDir()), modDirectory);
			Path runtimeDirectory = loader.getGameDir().resolve(RUNTIME_DIRECTORY);
			writeServerFiles(runtimeDirectory, settings);
			int port = LoopbackPort.findFree();
			Path universe = minecraft.getLevelSource().getBaseDir();
			CalciteProcess process = CalciteProcess.start(
				executable, runtimeDirectory, universe, levelId, port, line -> CALCITE_OUTPUT.info("[Calcite] {}", line)
			);
			CalciteSession session = new CalciteSession(process, port, levelName);
			CalciteSessions.begin(session);
			minecraft.gui.setScreen(new StartingScreen(session));
		} catch (LaunchException e) {
			CALCITE_OUTPUT.error("Could not start Calcite for world {}", levelId, e);
			LaunchFailure.show(minecraft, e);
		}
	}

	private static void writeServerFiles(final Path runtimeDirectory, final ServerSettings settings) throws LaunchException {
		try {
			ServerFiles.write(runtimeDirectory, settings);
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.files", List.of(runtimeDirectory.toString(), String.valueOf(e.getMessage())), e);
		}
	}
}
