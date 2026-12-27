package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.world.Freecam;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class FreecamTurnMixin {
	/** Mouse movement turns the free camera, not the player. */
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void cry$turnCamera(double xo, double yo, CallbackInfo ci) {
		if (!((Object) this instanceof LocalPlayer)) return;
		Freecam f = ModuleManager.get(Freecam.class);
		if (f == null || !f.active()) return;
		f.turn(xo, yo);
		ci.cancel();
	}
}
