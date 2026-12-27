package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.sky.CustomSky;
import dev.cry.client.sky.SkyTexture;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Shadow private FogType getFogType(Camera camera) { throw new AssertionError(); }

	@Inject(method = "setupFog", at = @At("RETURN"))
	private void cry$skyFog(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		var s = ModuleManager.SKY;
		if (!ModuleManager.on(s) || !s.matchFog.get() || !SkyTexture.ready) return;
		DimensionType.Skybox sky = level.dimensionType().skybox();
		if (sky == DimensionType.Skybox.NONE || (sky == DimensionType.Skybox.END && !s.inEnd.get())) return;
		if (getFogType(camera) != FogType.ATMOSPHERIC) return;
		int c = SkyTexture.horizonColor;
		float d = CustomSky.dayFactor;
		FogData fog = cir.getReturnValue();
		fog.color.set(((c >> 16) & 255) / 255f * d, ((c >> 8) & 255) / 255f * d, (c & 255) / 255f * d, fog.color.w());
	}

	/** Custom Fog: thick colored distance fog (only in open air, not underwater or in lava). */
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void cry$customFog(Camera camera, int renderDistanceInChunks, DeltaTracker deltaTracker, float darkenWorldAmount, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		var f = ModuleManager.get(dev.cry.client.module.render.CustomFog.class);
		if (!ModuleManager.on(f) || getFogType(camera) != FogType.ATMOSPHERIC) return;
		f.apply(cir.getReturnValue());
	}
}
