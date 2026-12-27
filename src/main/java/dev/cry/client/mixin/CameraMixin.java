package dev.cry.client.mixin;

import dev.cry.client.CryClient;
import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void cry$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		Zoom z = ModuleManager.ZOOM;
		if (z == null) return;
		boolean held = z.isEnabled() && CryClient.ZOOM_KEY != null && CryClient.ZOOM_KEY.isDown() && Minecraft.getInstance().gui.screen() == null;
		float target = held ? (float) (z.amount.get() * z.scrollFactor) : 1f;
		if (!held) z.scrollFactor = 1f;
		if (z.smooth.get()) z.current += (target - z.current) * 0.25f;
		else z.current = target;
		if (Math.abs(z.current - 1f) < 0.01f && !held) z.current = 1f;
		if (z.current != 1f) cir.setReturnValue(cir.getReturnValue() / z.current);
	}
}
