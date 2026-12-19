package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.host.HostRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.chat.ChatListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatListener.class)
public abstract class ChatListenerMixin {
	@ModifyExpressionValue(method = "isSenderLocalPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isLocalServer()Z"))
	private boolean calcite$hosting(final boolean localServer) {
		return localServer || HostRules.hosting();
	}
}
