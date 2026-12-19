package com.commonpowered.calcite.singleplayer;

import com.commonpowered.calcite.singleplayer.launch.CalciteConfig;
import com.commonpowered.calcite.singleplayer.launch.LaunchException;
import com.commonpowered.calcite.singleplayer.session.ShutdownStop;
import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

public final class CalciteSingleplayer implements ClientModInitializer {
	public static final String MOD_ID = "calcite-singleplayer";
	private static final Logger LOGGER = LogUtils.getLogger();

	@Override
	public void onInitializeClient() {
		try {
			CalciteConfig.load(FabricLoader.getInstance().getConfigDir());
		} catch (LaunchException e) {
			LOGGER.error("Calcite Singleplayer config is invalid", e);
		}
		Runtime.getRuntime().addShutdownHook(new Thread(ShutdownStop::run, "Calcite shutdown"));
	}

	public static Path modDirectory() {
		return FabricLoader.getInstance()
			.getModContainer(MOD_ID)
			.orElseThrow()
			.getOrigin()
			.getPaths()
			.getFirst()
			.toAbsolutePath()
			.getParent();
	}
}
