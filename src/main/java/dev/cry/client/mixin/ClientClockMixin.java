package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientClockManager.ClientClockInstance.class)
public class ClientClockMixin {
	@Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
	private void cry$timeChanger(CallbackInfoReturnable<Long> cir) {
		var t = ModuleManager.TIME;
		if (ModuleManager.on(t)) cir.setReturnValue(t.map(cir.getReturnValue()));
	}

	@Inject(method = "partialTick", at = @At("RETURN"), cancellable = true)
	private void cry$timeChangerPartial(CallbackInfoReturnable<Float> cir) {
		var t = ModuleManager.TIME;
		if (ModuleManager.on(t) && !t.cycle.get()) cir.setReturnValue(0f);
	}
}
