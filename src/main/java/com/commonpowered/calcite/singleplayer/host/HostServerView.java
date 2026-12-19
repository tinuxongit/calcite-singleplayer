package com.commonpowered.calcite.singleplayer.host;

import com.commonpowered.calcite.singleplayer.session.CalciteSession;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.WorldData;
import org.jspecify.annotations.Nullable;

public final class HostServerView extends IntegratedServer {
	private static @Nullable HostServerView instance;

	private HostServerView() {
		super(null, null, null, null, null, Optional.empty(), null, null);
	}

	public static @Nullable IntegratedServer orVanilla(final @Nullable IntegratedServer vanilla) {
		if (vanilla != null || CalciteSessions.connected().isEmpty()) {
			return vanilla;
		}
		HostServerView view = instance;
		if (view == null) {
			view = allocate();
			instance = view;
		}
		return view;
	}

	private static HostServerView allocate() {
		try {
			Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
			Field theUnsafe = unsafeClass.getDeclaredField("theUnsafe");
			theUnsafe.setAccessible(true);
			Object unsafe = theUnsafe.get(null);
			return HostServerView.class.cast(unsafeClass.getMethod("allocateInstance", Class.class).invoke(unsafe, HostServerView.class));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Could not create the view of Calcite's host state", e);
		}
	}

	private static HostControl control() {
		return CalciteSessions.connected().map(CalciteSession::host).orElseThrow();
	}

	private static HostState state() {
		return control().state();
	}

	@Override
	public boolean isSingleplayerOwner(final NameAndId nameAndId) {
		return nameAndId.name().equalsIgnoreCase(state().ownerName());
	}

	@Override
	public WorldData getWorldData() {
		return state().worldData();
	}

	@Override
	public String getMotd() {
		return state().motd();
	}

	@Override
	public @Nullable GameType getPersonalGameMode() {
		return Minecraft.getInstance().player == null ? null : state().personalGameMode();
	}

	@Override
	public boolean isDemo() {
		return Minecraft.getInstance().isDemo();
	}

	@Override
	public boolean isHardcore() {
		return state().worldData().isHardcore();
	}

	@Override
	public boolean isStopped() {
		return false;
	}

	@Override
	public Optional<Path> getWorldScreenshotFile() {
		return state().iconFile();
	}

	@Override
	public MinecraftServer.MultiplayerScope getMultiplayerScope() {
		return state().published() ? MinecraftServer.MultiplayerScope.LAN : MinecraftServer.MultiplayerScope.OFF;
	}

	@Override
	public boolean isPublished() {
		return state().published();
	}

	@Override
	public int getPort() {
		return state().port();
	}

	@Override
	public boolean getGuestCommandAccess() {
		return state().guestCommandAccess();
	}

	@Override
	public boolean forceGameMode() {
		return state().forceGameMode();
	}

	@Override
	public void setWorldGameType(final GameType gameMode) {
		control().setWorldGameMode(gameMode);
	}

	@Override
	public void setPersonalGameType(final GameType gameMode) {
		if (Minecraft.getInstance().player != null) {
			control().setPersonalGameMode(gameMode);
		}
	}

	@Override
	public void setWorldAllowCommands(final boolean allowCommands) {
		control().setAllowCommands(allowCommands);
	}

	@Override
	public void setGuestCommandAccess(final boolean commandAccess) {
		control().setGuestCommandAccess(commandAccess);
	}

	@Override
	public void setForceGameMode(final boolean forceGameMode) {
		control().setForceGameMode(forceGameMode);
	}

	@Override
	public boolean publishServer(final MinecraftServer.MultiplayerScope scope, final int port) {
		if (scope == MinecraftServer.MultiplayerScope.OFF || this.isPublished()) {
			return false;
		}
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.prepareForMultiplayer();
		minecraft.getConnection().prepareKeyPair();
		return control().publish(port);
	}

	@Override
	public boolean unpublishServer() {
		return this.isPublished() && control().unpublish();
	}
}
