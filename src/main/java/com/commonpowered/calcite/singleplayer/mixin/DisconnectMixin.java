package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.screen.SavingWait;
import com.commonpowered.calcite.singleplayer.session.CalciteSessions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.SDLEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class DisconnectMixin {
	@Shadow
	@Final
	private SDLEventHandler sdlEventHandler;

	@WrapOperation(
		method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V")
	)
	private void calcite$awaitCalciteStop(final Minecraft minecraft, final Screen screen, final Operation<Void> original) {
		original.call(minecraft, SavingWait.awaitStop(minecraft, this.sdlEventHandler, screen));
	}

	@ModifyExpressionValue(method = "disconnectFromWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
	private boolean calcite$leaveLikeSingleplayer(final boolean localServer) {
		return localServer || CalciteSessions.connected().isPresent();
	}
}
