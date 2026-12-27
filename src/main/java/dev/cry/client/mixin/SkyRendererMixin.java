package dev.cry.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.SkyChanger;
import dev.cry.client.sky.CustomSky;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Shadow @Final private RenderTarget renderTarget;

	@Shadow private void renderSunMoonAndStars(RenderPass renderPass, PoseStack poseStack, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase, float rainBrightness, float starBrightness) { throw new AssertionError(); }

	@Shadow private void renderSunriseAndSunset(RenderPass renderPass, PoseStack poseStack, float sunAngle, Vector4fc sunriseAndSunsetColor) { throw new AssertionError(); }

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void cry$customSky(GpuBufferSlice skyFog, SkyRenderState state, CallbackInfo ci) {
		SkyChanger s = ModuleManager.SKY;
		if (!ModuleManager.on(s) || state.skybox == DimensionType.Skybox.NONE) return;
		boolean end = state.skybox == DimensionType.Skybox.END;
		if (end && !s.inEnd.get()) return;

		RenderSystem.setShaderFog(skyFog);
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
				.createRenderPass(() -> "Sky (Cry Client)", renderTarget.getColorTextureView(), Optional.empty(), renderTarget.getDepthTextureView(), OptionalDouble.empty())) {
			RenderSystem.bindDefaultUniforms(pass);
			if (!CustomSky.render(pass, state, s, end)) return; // texture not ready: fall back to vanilla this frame
			if (!end) {
				PoseStack pose = new PoseStack();
				if (s.sunset.get()) renderSunriseAndSunset(pass, pose, state.sunAngle, state.sunriseAndSunsetColor);
				if (s.sun.get() || s.stars.get()) {
					renderSunMoonAndStars(pass, pose, state.sunAngle, state.moonAngle, state.starAngle, state.moonPhase,
						s.sun.get() ? state.rainBrightness : 0f, s.stars.get() ? state.starBrightness : 0f);
				}
			}
		}
		ci.cancel();
	}
}
