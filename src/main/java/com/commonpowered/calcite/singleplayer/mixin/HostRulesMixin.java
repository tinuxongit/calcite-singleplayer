package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.host.HostRules;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Minecraft.class)
public abstract class HostRulesMixin {
	@WrapOperation(method = "runTick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;pause:Z", opcode = Opcodes.PUTFIELD))
	private void calcite$pauseLikeIntegrated(final Minecraft minecraft, final boolean pause, final Operation<Void> original) {
		original.call(minecraft, HostRules.pause(minecraft, pause));
	}

	@ModifyArg(method = "pauseGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setPauseScreen(ZZ)V"), index = 1)
	private boolean calcite$canPauseLikeIntegrated(final boolean canGameReallyBePaused) {
		return HostRules.canPause(canGameReallyBePaused);
	}

	@ModifyReturnValue(method = "isMultiplayerServer", at = @At("RETURN"))
	private boolean calcite$multiplayerWhenPublished(final boolean multiplayer) {
		return HostRules.multiplayer(multiplayer);
	}

	@ModifyArg(
		method = "createTitle",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/language/I18n;get(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"),
		index = 0
	)
	private String calcite$singleplayerTitle(final String key) {
		return HostRules.titleKey(key);
	}
}
