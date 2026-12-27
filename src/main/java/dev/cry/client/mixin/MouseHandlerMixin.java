package dev.cry.client.mixin;

import dev.cry.client.CryClient;
import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void cry$zoomScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		Zoom z = ModuleManager.ZOOM;
		Minecraft mc = Minecraft.getInstance();
		if (z == null || !z.isEnabled() || !z.scroll.get() || mc.gui.screen() != null || CryClient.ZOOM_KEY == null || !CryClient.ZOOM_KEY.isDown()) return;
		if (yoffset > 0) z.scrollFactor = Math.min(z.scrollFactor * 1.15f, 50f / (float) (double) z.amount.get());
		else if (yoffset < 0) z.scrollFactor = Math.max(z.scrollFactor / 1.15f, 1f / (float) (double) z.amount.get());
		ci.cancel();
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
	private double cry$zoomSensX(double x) {
		return ModuleManager.ZOOM == null ? x : x * ModuleManager.ZOOM.mouseFactor();
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
	private double cry$zoomSensY(double y) {
		return ModuleManager.ZOOM == null ? y : y * ModuleManager.ZOOM.mouseFactor();
	}
}
