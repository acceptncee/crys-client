package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureContents.class)
public class TextureContentsMixin {
	@Inject(method = "load", at = @At("RETURN"))
	private static void cry$itemColors(ResourceManager rm, Identifier location, CallbackInfoReturnable<TextureContents> cir) {
		var ic = ModuleManager.ITEM_COLORS;
		if (ic != null && ic.matches(location)) ic.process(cir.getReturnValue().image());
	}
}
