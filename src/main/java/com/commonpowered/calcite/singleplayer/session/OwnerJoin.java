package com.commonpowered.calcite.singleplayer.session;

import com.commonpowered.calcite.singleplayer.launch.LoopbackPort;
import com.commonpowered.calcite.singleplayer.mixin.MinecraftAccessor;
import com.commonpowered.calcite.singleplayer.screen.LaunchFailure;
import com.mojang.logging.LogUtils;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.Connection;
import net.minecraft.network.ServerConnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.server.network.EventLoopGroupHolder;
import org.slf4j.Logger;

public record OwnerJoin(LevelLoadTracker loadTracker, boolean newWorld, Instant loadStart) {
	private static final Logger LOGGER = LogUtils.getLogger();

	public void connect(final Minecraft minecraft, final CalciteSession session, final int port) {
		Duration worldLoadDuration = Duration.between(this.loadStart, Instant.now());
		Connection connection = new Connection(PacketFlow.CLIENTBOUND);
		InetSocketAddress address;
		try {
			address = new InetSocketAddress(LoopbackPort.address(), port);
			Connection.connect(address, EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()), connection).syncUninterruptibly();
		} catch (Exception e) {
			LOGGER.error("Could not connect to Calcite on port {}", port, e);
			session.markConnected();
			minecraft.disconnectWithProgressScreen();
			LaunchFailure.show(minecraft, Component.translatable("calcite.failed.connect", String.valueOf(e.getMessage())));
			return;
		}
		connection.initiateServerboundPlayConnection(
			ServerConnectionDetails.local(address),
			new ClientHandshakePacketListenerImpl(connection, minecraft, null, null, this.newWorld, worldLoadDuration, status -> {}, this.loadTracker, null)
		);
		connection.send(new ServerboundHelloPacket(minecraft.getUser().getName(), minecraft.getUser().getProfileId()));
		((MinecraftAccessor)minecraft).calcite$setPendingConnection(connection);
		session.markConnected();
	}
}
