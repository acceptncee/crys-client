package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.PowderedSnowFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PowderedSnowFogEnvironment.class)
public class PowderedSnowFogMixin {
	@Inject(method = "setupFog", at = @At("TAIL"))
	private void cry$noFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (ModuleManager.on(ModuleManager.NO_FOG) && ModuleManager.NO_FOG.snow.get()) {
			fog.environmentalStart = renderDistance * 2f;
			fog.environmentalEnd = renderDistance * 2.5f;
			fog.skyEnd = Math.max(fog.skyEnd, renderDistance);
			fog.cloudEnd = Math.max(fog.cloudEnd, renderDistance);
		}
	}
}
