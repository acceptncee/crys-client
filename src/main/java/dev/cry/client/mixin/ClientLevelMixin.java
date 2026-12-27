package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.Particles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
	@Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
	private void cry$blockBreak(BlockPos pos, BlockState state, CallbackInfo ci) {
		Particles p = ModuleManager.PARTICLES;
		if (ModuleManager.on(p) && (p.all.get() || !p.blockBreak.get())) ci.cancel();
	}

	@Inject(method = "addBreakingBlockEffects", at = @At("HEAD"), cancellable = true)
	private void cry$blockCrack(BlockPos pos, Direction direction, boolean playSound, CallbackInfo ci) {
		Particles p = ModuleManager.PARTICLES;
		if (ModuleManager.on(p) && (p.all.get() || !p.blockCrack.get())) ci.cancel();
	}
}
