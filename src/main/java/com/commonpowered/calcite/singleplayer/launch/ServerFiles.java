package com.commonpowered.calcite.singleplayer.launch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

public final class ServerFiles {
	private static final String PROPERTIES_FILE = "server.properties";
	private static final String EULA_FILE = "eula.txt";
	private static final String OPS_FILE = "ops.json";
	private static final String EULA_KEY = "eula";
	private static final int OWNER_PERMISSION_LEVEL = 4;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ServerFiles() {
	}

	public static void write(final Path directory, final ServerSettings settings) throws IOException {
		Files.createDirectories(directory);
		writeProperties(directory.resolve(PROPERTIES_FILE), settings);
		acceptEula(directory.resolve(EULA_FILE));
		writeOps(directory.resolve(OPS_FILE), settings);
	}

	public static UUID offlinePlayerId(final String playerName) {
		return UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes(StandardCharsets.UTF_8));
	}

	private static void writeProperties(final Path file, final ServerSettings settings) throws IOException {
		Properties properties = new Properties();
		if (Files.exists(file)) {
			try (InputStream input = Files.newInputStream(file)) {
				properties.load(input);
			}
		}
		properties.setProperty("server-ip", LoopbackPort.HOST);
		properties.setProperty("online-mode", "false");
		properties.setProperty("enforce-secure-profile", "false");
		properties.setProperty("max-players", "8");
		properties.setProperty("spawn-protection", "0");
		properties.setProperty("allow-flight", "true");
		properties.setProperty("network-compression-threshold", "-1");
		properties.setProperty("rate-limit", "0");
		properties.setProperty("chat-spam-threshold-seconds", "0");
		properties.setProperty("command-spam-threshold-seconds", "0");
		properties.setProperty("white-list", "false");
		properties.setProperty("enable-rcon", "false");
		properties.setProperty("enable-query", "false");
		properties.setProperty("op-permission-level", Integer.toString(OWNER_PERMISSION_LEVEL));
		properties.setProperty("motd", settings.motd());
		properties.setProperty("gamemode", settings.gameMode());
		properties.setProperty("difficulty", settings.difficulty());
		properties.setProperty("hardcore", Boolean.toString(settings.hardcore()));
		properties.setProperty("view-distance", Integer.toString(settings.viewDistance()));
		properties.setProperty("simulation-distance", Integer.toString(settings.simulationDistance()));
		properties.setProperty("entity-broadcast-range-percentage", Integer.toString(settings.entityBroadcastRangePercentage()));
		properties.setProperty("sync-chunk-writes", Boolean.toString(settings.syncChunkWrites()));
		try (OutputStream output = Files.newOutputStream(file)) {
			properties.store(output, "Minecraft server properties");
		}
	}

	private static void acceptEula(final Path file) throws IOException {
		List<String> lines = Files.exists(file) ? Files.readAllLines(file, StandardCharsets.ISO_8859_1) : List.of();
		List<String> updated = new ArrayList<>();
		boolean replaced = false;
		for (String line : lines) {
			if (isEulaLine(line)) {
				if (!replaced) {
					updated.add(EULA_KEY + "=true");
					replaced = true;
				}
			} else {
				updated.add(line);
			}
		}
		if (!replaced) {
			updated.addFirst(EULA_KEY + "=true");
		}
		Files.write(file, updated, StandardCharsets.ISO_8859_1);
	}

	private static boolean isEulaLine(final String line) {
		String trimmed = line.strip();
		int separator = trimmed.indexOf('=');
		return separator >= 0 && trimmed.substring(0, separator).strip().equals(EULA_KEY);
	}

	private static void writeOps(final Path file, final ServerSettings settings) throws IOException {
		JsonArray ops = new JsonArray();
		if (settings.allowCommands()) {
			JsonObject owner = new JsonObject();
			owner.addProperty("uuid", offlinePlayerId(settings.playerName()).toString());
			owner.addProperty("name", settings.playerName());
			owner.addProperty("level", OWNER_PERMISSION_LEVEL);
			owner.addProperty("bypassesPlayerLimit", false);
			ops.add(owner);
		}
		Files.writeString(file, GSON.toJson(ops), StandardCharsets.UTF_8);
	}
}
