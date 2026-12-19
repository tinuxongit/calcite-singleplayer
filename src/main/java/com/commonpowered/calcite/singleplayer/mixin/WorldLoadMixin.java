package com.commonpowered.calcite.singleplayer.mixin;

import com.commonpowered.calcite.singleplayer.CalciteSingleplayer;
import com.commonpowered.calcite.singleplayer.session.SessionLauncher;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.server.WorldStem;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class WorldLoadMixin {
	@Inject(method = "doWorldLoad", at = @At("HEAD"), cancellable = true)
	private void calcite$launchCalcite(
		final LevelStorageSource.LevelStorageAccess access,
		final PackRepository packRepository,
		final WorldStem worldStem,
		final Optional<GameRules> gameRules,
		final boolean newWorld,
		final CallbackInfo callback
	) {
		SessionLauncher.launch((Minecraft)(Object)this, access, worldStem, gameRules, newWorld, CalciteSingleplayer.modDirectory());
		callback.cancel();
	}
}
