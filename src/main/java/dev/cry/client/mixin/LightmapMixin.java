package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public class LightmapMixin {
	/** Night-vision style fullbright: everything lit evenly, colors stay natural (no cyan clipping at night). */
	@Inject(method = "extract", at = @At("TAIL"))
	private void cry$fullbright(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
		var f = ModuleManager.FULLBRIGHT;
		if (!ModuleManager.on(f)) return;
		float s = f.strength.getFloat() / 100f;
		state.nightVisionEffectIntensity = Math.max(state.nightVisionEffectIntensity, s);
		state.nightVisionColor = LightmapRenderStateExtractor.WHITE;
		state.brightness = Math.max(state.brightness, s);
		state.darknessEffectScale = 0f;
		state.needsUpdate = true;
	}
}
