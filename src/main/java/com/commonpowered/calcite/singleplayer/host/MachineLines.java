package com.commonpowered.calcite.singleplayer.host;

import com.commonpowered.calcite.singleplayer.loading.StatusMap;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;

public final class MachineLines implements Consumer<JsonObject> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Minecraft minecraft;
	private final HostState state;
	private final LevelLoadTracker loadTracker;
	private final StatusMap statusMap;

	public MachineLines(final Minecraft minecraft, final HostState state, final LevelLoadTracker loadTracker, final StatusMap statusMap) {
		this.minecraft = minecraft;
		this.state = state;
		this.loadTracker = loadTracker;
		this.statusMap = statusMap;
	}

	@Override
	public void accept(final JsonObject message) {
		switch (message.get("type").getAsString()) {
			case "load" -> this.minecraft.execute(() -> this.load(message));
			case "chunks" -> {
				String statuses = message.get("statuses").getAsString();
				this.minecraft.execute(() -> this.statusMap.update(statuses));
			}
			case "publish" -> this.state.answerPublish(message.get("success").getAsBoolean());
			case "unpublish" -> this.state.answerUnpublish(message.get("success").getAsBoolean());
			case "state" -> {
				HostReport report = HostReport.of(message);
				this.minecraft.execute(() -> this.applyState(report));
			}
			default -> LOGGER.warn("Unknown Calcite message {}", message);
		}
	}

	private void load(final JsonObject message) {
		switch (message.get("event").getAsString()) {
			case "start" -> this.loadTracker.start(stage(message), message.get("total").getAsInt());
			case "update" -> this.loadTracker.update(stage(message), message.get("ready").getAsInt(), message.get("total").getAsInt());
			case "finish" -> this.loadTracker.finish(stage(message));
			case "focus" -> this.loadTracker.updateFocus(
				ResourceKey.create(Registries.DIMENSION, Identifier.parse(message.get("dimension").getAsString())),
				new ChunkPos(message.get("x").getAsInt(), message.get("z").getAsInt())
			);
			default -> LOGGER.warn("Unknown Calcite load event {}", message);
		}
	}

	private void applyState(final HostReport report) {
		if (this.state.apply(report) && this.minecraft.gui.screen() instanceof WorldOptionsScreen screen) {
			screen.onDefaultGameModeChanged(report.worldGameMode());
		}
	}

	private static LevelLoadListener.Stage stage(final JsonObject message) {
		return LevelLoadListener.Stage.valueOf(message.get("stage").getAsString().toUpperCase(Locale.ROOT));
	}
}
