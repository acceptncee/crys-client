package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.world.Freecam;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class FreecamHandMixin {
	/** No floating first-person hand while the camera is away from the player. */
	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void cry$hideHand(CallbackInfo ci) {
		Freecam f = ModuleManager.get(Freecam.class);
		if (f != null && f.active()) ci.cancel();
	}
}
