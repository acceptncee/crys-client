package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
	@ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int cry$outlineColor(int color) {
		return ModuleManager.on(ModuleManager.BLOCK_OUTLINE) ? ModuleManager.BLOCK_OUTLINE.color.color() : color;
	}

	@ModifyVariable(method = "submitHitOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float cry$outlineWidth(float width) {
		return ModuleManager.on(ModuleManager.BLOCK_OUTLINE) ? ModuleManager.BLOCK_OUTLINE.width.getFloat() : width;
	}
}
