package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	/** Each fire quad gets its own matrix right before it's built, so moving it here always works. */
	@Inject(method = "buildFireQuad", at = @At("HEAD"))
	private static void cry$lowFire(TextureAtlasSprite sprite, VertexConsumer builder, Matrix4f pose, CallbackInfo ci) {
		if (ModuleManager.on(ModuleManager.LOW_FIRE)) {
			pose.translate(0f, -ModuleManager.LOW_FIRE.height.getFloat(), 0f);
			float s = ModuleManager.LOW_FIRE.size.getFloat();
			pose.scale(s, s, 1f);
		}
	}
}
