package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {
	@ModifyExpressionValue(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
	private boolean calcite$saveAndQuitLabel(final boolean localServer) {
		return localServer || CalciteSessions.connected().isPresent();
	}
}
