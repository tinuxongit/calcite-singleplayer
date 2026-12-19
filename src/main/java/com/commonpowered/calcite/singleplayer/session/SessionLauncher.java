package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.host.ClientOptions;
import com.commonpowered.calcite.singleplayer.host.HostControl;
import com.commonpowered.calcite.singleplayer.host.HostState;
import com.commonpowered.calcite.singleplayer.host.MachineLines;
import com.commonpowered.calcite.singleplayer.launch.CalciteConfig;
import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.launch.ClientJar;
import com.commonpowered.calcite.singleplayer.launch.ExecutableLocator;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import com.commonpowered.calcite.singleplayer.loading.StatusMap;
import com.commonpowered.calcite.singleplayer.screen.CalciteLoadingScreen;
import com.commonpowered.calcite.singleplayer.screen.LaunchFailure;
import com.commonpowered.calcite.singleplayer.world.WorldHandoff;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.quickplay.QuickPlayLog;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import org.slf4j.Logger;

public final class SessionLauncher {
	private static final Logger CALCITE_OUTPUT = LogUtils.getLogger();
	private static final String RUNTIME_DIRECTORY = "calcite";
	private static final int SPAWN_MAP_RADIUS = 5;
	private static final int MIN_MAP_RADIUS = 3;
	private static final int STATUS_RADIUS = Math.max(SPAWN_MAP_RADIUS, MIN_MAP_RADIUS) + ChunkLevel.RADIUS_AROUND_FULL_CHUNK + 1;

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
		Instant loadStart = Instant.now();
		LevelLoadTracker loadTracker = new LevelLoadTracker(newWorld ? LevelLoadTracker.LEVEL_LOAD_CLOSE_DELAY_MS : 0L);
		StatusMap statusMap = new StatusMap(STATUS_RADIUS);
		loadTracker.setServerChunkStatusView(statusMap);
		WorldData worldData = worldStem.worldDataAndGenSettings().data();
		String levelId = access.getLevelId();
		GameProfile owner = minecraft.getGameProfile();
		ClientOptions options = ClientOptions.of(minecraft.options);
		HostState state = new HostState(owner.name(), worldData, access.getIconFile());
		try {
			WorldHandoff.writeAndRelease(access, worldStem, gameRules, newWorld, minecraft.getFixerUpper());
			FabricLoader loader = FabricLoader.getInstance();
			Path executable = ExecutableLocator.locate(CalciteConfig.load(loader.getConfigDir()), modDirectory);
			Path clientJar = ClientJar.locate(loader);
			Path runtimeDirectory = runtimeDirectory(loader.getGameDir().resolve(RUNTIME_DIRECTORY));
			CalciteProcess process = CalciteProcess.start(
				executable,
				runtimeDirectory,
				minecraft.getLevelSource().getBaseDir(),
				levelId,
				LaunchRequest.of(owner, clientJar, options, STATUS_RADIUS),
				line -> CALCITE_OUTPUT.info("[Calcite] {}", line),
				new MachineLines(minecraft, state, loadTracker, statusMap)
			);
			CalciteSession session = new CalciteSession(process, new HostControl(process, state, options));
			CalciteSessions.begin(session);
			minecraft.updateReportEnvironment(ReportEnvironment.local());
			minecraft.quickPlayLog().setWorldData(QuickPlayLog.Type.SINGLEPLAYER, levelId, worldData.getLevelName());
			minecraft.gui.setScreen(new CalciteLoadingScreen(session, new OwnerJoin(loadTracker, newWorld, loadStart)));
		} catch (LaunchException e) {
			CALCITE_OUTPUT.error("Could not start Calcite for world {}", levelId, e);
			LaunchFailure.show(minecraft, e);
		}
	}

	private static Path runtimeDirectory(final Path directory) throws LaunchException {
		try {
			return Files.createDirectories(directory);
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.folder", List.of(directory.toString(), String.valueOf(e.getMessage())), e);
		}
	}
}
