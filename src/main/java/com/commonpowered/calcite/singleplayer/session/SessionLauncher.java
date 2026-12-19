package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.CalciteSingleplayer;
import com.commonpowered.calcite.singleplayer.host.ClientOptions;
import com.commonpowered.calcite.singleplayer.host.HostControl;
import com.commonpowered.calcite.singleplayer.host.HostState;
import com.commonpowered.calcite.singleplayer.host.MachineLines;
import com.commonpowered.calcite.singleplayer.install.BuildSource;
import com.commonpowered.calcite.singleplayer.install.CalciteInstaller;
import com.commonpowered.calcite.singleplayer.install.InstallTask;
import com.commonpowered.calcite.singleplayer.install.InstalledBuilds;
import com.commonpowered.calcite.singleplayer.launch.CalciteConfig;
import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.commonpowered.calcite.singleplayer.launch.ClientJar;
import com.commonpowered.calcite.singleplayer.launch.ExecutableLocator;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import com.commonpowered.calcite.singleplayer.loading.StatusMap;
import com.commonpowered.calcite.singleplayer.screen.CalciteLoadingScreen;
import com.commonpowered.calcite.singleplayer.screen.InstallScreen;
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
import net.minecraft.SharedConstants;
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
	private static final String VERSIONS_DIRECTORY = "versions";
	private static final int SPAWN_MAP_RADIUS = 5;
	private static final int MIN_MAP_RADIUS = 3;
	private static final int STATUS_RADIUS = Math.max(SPAWN_MAP_RADIUS, MIN_MAP_RADIUS) + ChunkLevel.RADIUS_AROUND_FULL_CHUNK + 1;
	private static final BuildSource BUILD_SOURCE = new BuildSource(userAgent());

	private record HandedOffWorld(String levelId, String levelName, boolean newWorld, HostState state, Instant loadStart) {
	}

	private SessionLauncher() {
	}

	public static void launch(
		final Minecraft minecraft,
		final LevelStorageSource.LevelStorageAccess access,
		final WorldStem worldStem,
		final Optional<GameRules> gameRules,
		final boolean newWorld
	) {
		minecraft.disconnectWithProgressScreen();
		Instant loadStart = Instant.now();
		WorldData worldData = worldStem.worldDataAndGenSettings().data();
		String levelId = access.getLevelId();
		HostState state = new HostState(minecraft.getGameProfile().name(), worldData, access.getIconFile());
		HandedOffWorld world = new HandedOffWorld(levelId, worldData.getLevelName(), newWorld, state, loadStart);
		try {
			WorldHandoff.writeAndRelease(access, worldStem, gameRules, newWorld, minecraft.getFixerUpper());
			FabricLoader loader = FabricLoader.getInstance();
			CalciteConfig config = CalciteConfig.load(loader.getConfigDir());
			Optional<Path> configured = ExecutableLocator.configured(config);
			if (configured.isPresent()) {
				start(minecraft, world, configured.get());
				return;
			}
			Path versions = runtimeDirectory(loader).resolve(VERSIONS_DIRECTORY);
			CalciteInstaller installer = new CalciteInstaller(
				BUILD_SOURCE,
				new InstalledBuilds(versions),
				config.manifest(),
				SharedConstants.getCurrentVersion().name(),
				config.file()
			);
			minecraft.gui.setScreen(new InstallScreen(InstallTask.start(installer), executable -> start(minecraft, world, executable)));
		} catch (LaunchException e) {
			CALCITE_OUTPUT.error("Could not start Calcite for world {}", levelId, e);
			LaunchFailure.show(minecraft, e);
		}
	}

	private static void start(final Minecraft minecraft, final HandedOffWorld world, final Path executable) {
		LevelLoadTracker loadTracker = new LevelLoadTracker(world.newWorld() ? LevelLoadTracker.LEVEL_LOAD_CLOSE_DELAY_MS : 0L);
		StatusMap statusMap = new StatusMap(STATUS_RADIUS);
		loadTracker.setServerChunkStatusView(statusMap);
		GameProfile owner = minecraft.getGameProfile();
		ClientOptions options = ClientOptions.of(minecraft.options);
		try {
			FabricLoader loader = FabricLoader.getInstance();
			Path clientJar = ClientJar.locate(loader);
			CalciteProcess process = CalciteProcess.start(
				executable,
				runtimeDirectory(loader),
				minecraft.getLevelSource().getBaseDir(),
				world.levelId(),
				LaunchRequest.of(owner, clientJar, options, STATUS_RADIUS),
				line -> CALCITE_OUTPUT.info("[Calcite] {}", line),
				new MachineLines(minecraft, world.state(), loadTracker, statusMap)
			);
			CalciteSession session = new CalciteSession(process, new HostControl(process, world.state(), options));
			CalciteSessions.begin(session);
			minecraft.updateReportEnvironment(ReportEnvironment.local());
			minecraft.quickPlayLog().setWorldData(QuickPlayLog.Type.SINGLEPLAYER, world.levelId(), world.levelName());
			minecraft.gui.setScreen(new CalciteLoadingScreen(session, new OwnerJoin(loadTracker, world.newWorld(), world.loadStart())));
		} catch (LaunchException e) {
			CALCITE_OUTPUT.error("Could not start Calcite for world {}", world.levelId(), e);
			LaunchFailure.show(minecraft, e);
		}
	}

	private static Path runtimeDirectory(final FabricLoader loader) throws LaunchException {
		Path directory = loader.getGameDir().resolve(RUNTIME_DIRECTORY);
		try {
			return Files.createDirectories(directory);
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.folder", List.of(directory.toString(), String.valueOf(e.getMessage())), e);
		}
	}

	private static String userAgent() {
		String version = FabricLoader.getInstance()
			.getModContainer(CalciteSingleplayer.MOD_ID)
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
			.orElseThrow();
		return CalciteSingleplayer.MOD_ID + "/" + version;
	}
}
