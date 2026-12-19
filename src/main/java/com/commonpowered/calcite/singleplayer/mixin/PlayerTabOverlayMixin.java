package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.host.HostRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
	private boolean calcite$hideAloneLikeSingleplayer(final boolean localServer) {
		return localServer || HostRules.hosting();
	}
}
