package com.commonpowered.calcite.singleplayer.host;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.level.GameType;
import org.jspecify.annotations.Nullable;

public record HostReport(
	GameType worldGameMode,
	@Nullable GameType personalGameMode,
	boolean allowCommands,
	boolean guestCommandAccess,
	boolean forceGameMode,
	boolean published,
	int port
) {
	public static HostReport of(final JsonObject state) {
		JsonElement personal = state.get("personal_game_mode");
		return new HostReport(
			GameType.byId(state.get("world_game_mode").getAsInt()),
			personal.isJsonNull() ? null : GameType.byId(personal.getAsInt()),
			state.get("allow_commands").getAsBoolean(),
			state.get("guest_command_access").getAsBoolean(),
			state.get("force_game_mode").getAsBoolean(),
			state.get("published").getAsBoolean(),
			state.get("port").getAsInt()
		);
	}
}
