package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.host.HostServerView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.social.PresenceHandler;
import net.minecraft.client.server.IntegratedServer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PresenceHandler.class)
public abstract class PresenceHandlerMixin {
	@ModifyExpressionValue(
		method = "getPresenceStatus",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getSingleplayerServer()Lnet/minecraft/client/server/IntegratedServer;")
	)
	private @Nullable IntegratedServer calcite$hostView(final @Nullable IntegratedServer server) {
		return HostServerView.orVanilla(server);
	}
}
