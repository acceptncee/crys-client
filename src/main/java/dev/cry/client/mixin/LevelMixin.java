package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class LevelMixin {
	@Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
	private void cry$rain(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel && ModuleManager.on(ModuleManager.CLEAR_WEATHER))
			cir.setReturnValue(cir.getReturnValue() * (1f - ModuleManager.CLEAR_WEATHER.rain.getFloat() / 100f));
	}

	@Inject(method = "getThunderLevel", at = @At("RETURN"), cancellable = true)
	private void cry$thunder(float a, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientLevel && ModuleManager.on(ModuleManager.CLEAR_WEATHER))
			cir.setReturnValue(cir.getReturnValue() * (1f - ModuleManager.CLEAR_WEATHER.thunder.getFloat() / 100f));
	}
}
