package com.commonpowered.calcite.singleplayer.launch;

public record ServerSettings(
	String playerName,
	String motd,
	String gameMode,
	String difficulty,
	boolean hardcore,
	boolean allowCommands,
	int viewDistance,
	int simulationDistance,
	int entityBroadcastRangePercentage,
	boolean syncChunkWrites
) {
}
