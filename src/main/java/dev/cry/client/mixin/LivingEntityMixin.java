package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true)
	private void cry$slowSwing(SwingAnimation animation, CallbackInfoReturnable<Integer> cir) {
		if (!ModuleManager.on(ModuleManager.SLOW_SWING)) return;
		Object self = this;
		if (!(self instanceof AbstractClientPlayer)) return; // never touch the integrated server's entities
		boolean own = self == Minecraft.getInstance().player;
		if (!own && !ModuleManager.SLOW_SWING.othersToo.get()) return;
		cir.setReturnValue(Math.round(cir.getReturnValue() * ModuleManager.SLOW_SWING.slowness.getFloat()));
	}
}
