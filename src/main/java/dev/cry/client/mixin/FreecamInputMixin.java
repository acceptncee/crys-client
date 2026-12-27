package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.world.Freecam;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class FreecamInputMixin extends ClientInput {
	/** While in freecam the player stands still; the keys move the camera instead. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void cry$freezePlayer(CallbackInfo ci) {
		Freecam f = ModuleManager.get(Freecam.class);
		if (f == null || !f.active()) return;
		this.keyPresses = Input.EMPTY;
		this.moveVector = Vec2.ZERO;
	}
}
