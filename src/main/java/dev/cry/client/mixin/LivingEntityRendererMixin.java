package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
	private void cry$ownNametag(LivingEntity entity, double dist, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (ModuleManager.on(ModuleManager.OWN_NAMETAG) && entity == mc.player && !mc.options.getCameraType().isFirstPerson() && !mc.gui.hud.isHidden())
			cir.setReturnValue(true);
	}
}
