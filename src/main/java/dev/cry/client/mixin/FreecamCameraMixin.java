package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.world.Freecam;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class FreecamCameraMixin {
	@Shadow private boolean detached;
	@Shadow protected abstract void setPosition(double x, double y, double z);
	@Shadow protected abstract void setRotation(float yRot, float xRot);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void cry$freecam(float partialTicks, CallbackInfo ci) {
		Freecam f = ModuleManager.get(Freecam.class);
		if (f == null || !f.active()) return;
		setPosition(Mth.lerp(partialTicks, f.px, f.x), Mth.lerp(partialTicks, f.py, f.y), Mth.lerp(partialTicks, f.pz, f.z));
		setRotation(f.yaw, f.pitch);
		detached = true;
	}
}
