package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Unique private boolean cry$inMultiplier = false;

	@Shadow public abstract void createTrackingEmitter(Entity entity, ParticleOptions particle, int lifeTime);

	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void cry$hideParticle(ParticleOptions options, double x, double y, double z, double xa, double ya, double za, CallbackInfoReturnable<Particle> cir) {
		if (ModuleManager.PARTICLES != null && ModuleManager.PARTICLES.hides(options.getType())) cir.setReturnValue(null);
	}

	@Inject(method = "createParticle", at = @At("RETURN"))
	private void cry$lowDetailExplosion(ParticleOptions options, double x, double y, double z, double xa, double ya, double za, CallbackInfoReturnable<Particle> cir) {
		Particle p = cir.getReturnValue();
		var mod = ModuleManager.PARTICLES;
		if (p == null || mod == null || !mod.lowDetailExplosion(options.getType())) return;
		p.scale(mod.explosionSize.getFloat() / 100f);
		if (p instanceof net.minecraft.client.particle.SingleQuadParticle q) ((dev.cry.client.mixin.SingleQuadParticleAccessor) q).cry$setAlpha(mod.explosionOpacity.getFloat() / 100f);
	}

	@Inject(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V", at = @At("HEAD"), cancellable = true)
	private void cry$emitter(Entity entity, ParticleOptions particle, int lifeTime, CallbackInfo ci) {
		if (ModuleManager.PARTICLES == null) return;
		if (ModuleManager.PARTICLES.hides(particle.getType())) { ci.cancel(); return; }
		int mult = ModuleManager.PARTICLES.hitMultiplier(particle.getType());
		if (mult > 1 && !cry$inMultiplier) {
			cry$inMultiplier = true;
			try { for (int i = 1; i < mult; i++) createTrackingEmitter(entity, particle, lifeTime); }
			finally { cry$inMultiplier = false; }
		}
	}
}
