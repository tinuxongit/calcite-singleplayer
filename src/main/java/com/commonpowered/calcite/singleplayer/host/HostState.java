package com.commonpowered.calcite.singleplayer.host;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.WorldData;
import org.jspecify.annotations.Nullable;

public final class HostState {
	private static final int NO_PORT = -1;
	private final String ownerName;
	private final String motd;
	private final WorldData worldData;
	private final Optional<Path> iconFile;
	private final AtomicReference<@Nullable CompletableFuture<Boolean>> publishAnswer = new AtomicReference<>();
	private final AtomicReference<@Nullable CompletableFuture<Boolean>> unpublishAnswer = new AtomicReference<>();
	private @Nullable GameType personalGameMode;
	private boolean guestCommandAccess;
	private boolean forceGameMode;
	private volatile boolean published;
	private int port = NO_PORT;

	public HostState(final String ownerName, final WorldData worldData, final Optional<Path> iconFile) {
		this.ownerName = ownerName;
		this.motd = ownerName + " - " + worldData.getLevelName();
		this.worldData = worldData;
		this.iconFile = iconFile;
	}

	public String ownerName() {
		return this.ownerName;
	}

	public String motd() {
		return this.motd;
	}

	public WorldData worldData() {
		return this.worldData;
	}

	public Optional<Path> iconFile() {
		return this.iconFile;
	}

	public @Nullable GameType personalGameMode() {
		return this.personalGameMode;
	}

	public boolean guestCommandAccess() {
		return this.guestCommandAccess;
	}

	public boolean forceGameMode() {
		return this.forceGameMode;
	}

	public boolean published() {
		return this.published;
	}

	public int port() {
		return this.port;
	}

	public boolean apply(final HostReport report) {
		boolean worldGameModeChanged = this.worldData.getGameType() != report.worldGameMode();
		this.worldData.setGameType(report.worldGameMode());
		this.worldData.setAllowCommands(report.allowCommands());
		this.personalGameMode = report.personalGameMode();
		this.guestCommandAccess = report.guestCommandAccess();
		this.forceGameMode = report.forceGameMode();
		this.published = report.published();
		this.port = report.port();
		return worldGameModeChanged;
	}

	void setPersonalGameMode(final GameType gameMode) {
		this.personalGameMode = gameMode;
	}

	void setGuestCommandAccess(final boolean access) {
		this.guestCommandAccess = access;
	}

	void setForceGameMode(final boolean forced) {
		this.forceGameMode = forced;
	}

	void setPublished(final boolean published, final int port) {
		this.published = published;
		this.port = published ? port : NO_PORT;
	}

	CompletableFuture<Boolean> expectPublishAnswer() {
		return expect(this.publishAnswer);
	}

	CompletableFuture<Boolean> expectUnpublishAnswer() {
		return expect(this.unpublishAnswer);
	}

	public void answerPublish(final boolean success) {
		answer(this.publishAnswer, success);
	}

	public void answerUnpublish(final boolean success) {
		answer(this.unpublishAnswer, success);
	}

	private static CompletableFuture<Boolean> expect(final AtomicReference<@Nullable CompletableFuture<Boolean>> slot) {
		CompletableFuture<Boolean> answer = new CompletableFuture<>();
		slot.set(answer);
		return answer;
	}

	private static void answer(final AtomicReference<@Nullable CompletableFuture<Boolean>> slot, final boolean success) {
		CompletableFuture<Boolean> answer = slot.getAndSet(null);
		if (answer != null) {
			answer.complete(success);
		}
	}
}
