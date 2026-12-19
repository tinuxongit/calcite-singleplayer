package com.commonpowered.calcite.singleplayer.host;

import com.commonpowered.calcite.singleplayer.launch.CalciteProcess;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import net.minecraft.world.level.GameType;
import org.slf4j.Logger;

public final class HostControl {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final long ANSWER_TIMEOUT_SECONDS = 10L;
	private final CalciteProcess process;
	private final HostState state;
	private boolean sentPause;
	private ClientOptions sentOptions;

	public HostControl(final CalciteProcess process, final HostState state, final ClientOptions launchOptions) {
		this.process = process;
		this.state = state;
		this.sentOptions = launchOptions;
	}

	public HostState state() {
		return this.state;
	}

	public void follow(final boolean paused, final ClientOptions options) {
		if (paused != this.sentPause) {
			this.sentPause = paused;
			JsonObject message = message("pause");
			message.addProperty("paused", paused);
			this.send(message);
		}
		if (!options.equals(this.sentOptions)) {
			this.sentOptions = options;
			JsonObject message = message("options");
			message.add("options", options.toJson());
			this.send(message);
		}
	}

	public void setWorldGameMode(final GameType gameMode) {
		this.state.worldData().setGameType(gameMode);
		JsonObject message = message("world_game_mode");
		message.addProperty("game_mode", gameMode.getName());
		this.send(message);
	}

	public void setPersonalGameMode(final GameType gameMode) {
		this.state.setPersonalGameMode(gameMode);
		JsonObject message = message("personal_game_mode");
		message.addProperty("game_mode", gameMode.getName());
		this.send(message);
	}

	public void setAllowCommands(final boolean allowed) {
		this.state.worldData().setAllowCommands(allowed);
		JsonObject message = message("allow_commands");
		message.addProperty("allowed", allowed);
		this.send(message);
	}

	public void setGuestCommandAccess(final boolean allowed) {
		this.state.setGuestCommandAccess(allowed);
		JsonObject message = message("guest_command_access");
		message.addProperty("allowed", allowed);
		this.send(message);
	}

	public void setForceGameMode(final boolean forced) {
		this.state.setForceGameMode(forced);
		JsonObject message = message("force_game_mode");
		message.addProperty("forced", forced);
		this.send(message);
	}

	public boolean publish(final int port) {
		CompletableFuture<Boolean> answer = this.state.expectPublishAnswer();
		JsonObject message = message("publish");
		message.addProperty("port", port);
		boolean published = this.send(message) && await(answer);
		if (published) {
			this.state.setPublished(true, port);
		}
		return published;
	}

	public boolean unpublish() {
		CompletableFuture<Boolean> answer = this.state.expectUnpublishAnswer();
		boolean unpublished = this.send(message("unpublish")) && await(answer);
		if (unpublished) {
			this.state.setPublished(false, 0);
		}
		return unpublished;
	}

	private boolean send(final JsonObject message) {
		try {
			this.process.send(message);
			return true;
		} catch (IOException e) {
			LOGGER.error("Could not send {} to Calcite", message, e);
			return false;
		}
	}

	private static boolean await(final CompletableFuture<Boolean> answer) {
		try {
			return answer.get(ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return false;
		} catch (ExecutionException | TimeoutException e) {
			LOGGER.error("Calcite did not answer in time", e);
			return false;
		}
	}

	private static JsonObject message(final String type) {
		JsonObject message = new JsonObject();
		message.addProperty("type", type);
		return message;
	}
}
