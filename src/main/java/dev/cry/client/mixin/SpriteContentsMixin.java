package dev.cry.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.ModuleManager;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.class)
public class SpriteContentsMixin {
	@Shadow @Final private NativeImage originalImage;

	@Inject(method = "<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V", at = @At("RETURN"))
	private void cry$itemColors(Identifier name, net.minecraft.client.resources.metadata.animation.FrameSize frameSize, NativeImage image, Optional<?> anim, List<?> meta, Optional<?> texInfo, CallbackInfo ci) {
		var ic = ModuleManager.ITEM_COLORS;
		if (ic != null && ic.matches(name)) ic.process(originalImage);
	}
}
