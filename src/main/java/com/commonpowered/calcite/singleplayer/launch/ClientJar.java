package com.commonpowered.calcite.singleplayer.launch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public final class ClientJar {
	private static final String GAME_MOD_ID = "minecraft";
	private static final String VERSION_ENTRY = "version.json";
	private static final String DATA_ENTRY = "data/minecraft/";

	private ClientJar() {
	}

	public static Path locate(final FabricLoader loader) throws LaunchException {
		List<Path> paths = loader.getModContainer(GAME_MOD_ID).map(ModContainer::getOrigin).map(origin -> origin.getPaths()).orElse(List.of());
		for (Path path : paths) {
			if (Files.isRegularFile(path) && holdsGameFiles(path)) {
				return path.toAbsolutePath();
			}
		}
		throw new LaunchException("calcite.failed.client_jar", List.of(paths.toString()));
	}

	private static boolean holdsGameFiles(final Path jar) throws LaunchException {
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			return zip.getEntry(VERSION_ENTRY) != null && zip.getEntry(DATA_ENTRY) != null;
		} catch (IOException e) {
			throw new LaunchException("calcite.failed.client_jar", List.of(jar + ": " + e.getMessage()), e);
		}
	}
}
