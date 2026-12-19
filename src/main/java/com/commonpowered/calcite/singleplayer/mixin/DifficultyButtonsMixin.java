package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.host.HostServerView;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.server.IntegratedServer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.gui.screens.WorldOptionsScreen$DifficultyButtons")
public abstract class DifficultyButtonsMixin {
	@ModifyExpressionValue(
		method = "updateDifficultyButtonsState",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getSingleplayerServer()Lnet/minecraft/client/server/IntegratedServer;")
	)
	private static @Nullable IntegratedServer calcite$hostView(final @Nullable IntegratedServer server) {
		return HostServerView.orVanilla(server);
	}
}
