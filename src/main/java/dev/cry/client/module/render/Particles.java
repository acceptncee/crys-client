package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;

public class Particles extends Module {
	public final BoolSetting all = add(new BoolSetting("Hide all", "Hide every particle", false));
	public final BoolSetting blockBreak = add(new BoolSetting("Block break", "Pieces when a block breaks", false));
	public final BoolSetting blockCrack = add(new BoolSetting("Mining cracks", "Bits while you mine", false));
	public final BoolSetting crits = add(new BoolSetting("Crits", "Critical hit stars", true));
	public final BoolSetting sharp = add(new BoolSetting("Enchant hits", "Blue sharpness hit particles", true));
	public final NumberSetting critMultiplier = add(new NumberSetting("Hit multiplier", "Show crit/enchant hit particles this many times (1 = normal)", 1, 1, 5, 1));
	public final BoolSetting sweep = add(new BoolSetting("Sweep", "Sword sweep attack", true));
	public final BoolSetting damage = add(new BoolSetting("Damage hearts", "Dark hearts when hitting mobs", true));
	public final ModeSetting explosions = add(new ModeSetting("Explosions", "Low detail = a few small, see-through puffs instead of a wall of smoke", "Low detail", "Normal", "Low detail", "Hidden"));
	public final NumberSetting explosionAmount = add(new NumberSetting("Low detail amount", "How many explosion puffs to keep", 25, 5, 100, 5)).visibleWhen(() -> explosions.is("Low detail"));
	public final NumberSetting explosionOpacity = add(new NumberSetting("Low detail opacity", "How see-through the puffs are", 40, 10, 100, 5)).visibleWhen(() -> explosions.is("Low detail"));
	public final NumberSetting explosionSize = add(new NumberSetting("Low detail size", "Size of the puffs", 60, 20, 100, 5)).visibleWhen(() -> explosions.is("Low detail"));
	public final BoolSetting potions = add(new BoolSetting("Potion swirls", "Effect particles on players", false));
	public final BoolSetting splashPotions = add(new BoolSetting("Splash potions", "Thrown potion burst", true));
	public final BoolSetting totem = add(new BoolSetting("Totem", "Totem of undying pop", true));
	public final BoolSetting smoke = add(new BoolSetting("Smoke", "Smoke and campfire smoke", false));
	public final BoolSetting weather = add(new BoolSetting("Rain splashes", "Rain hitting the ground", false));
	public final BoolSetting fireworks = add(new BoolSetting("Fireworks", "Firework sparks", true));
	public final BoolSetting portal = add(new BoolSetting("Portal", "Nether portal / ender particles", true));

	private int explosionCounter = 0;

	public boolean lowDetailExplosion(ParticleType<?> t) {
		return isEnabled() && !all.get() && explosions.is("Low detail") && t == ParticleTypes.EXPLOSION;
	}

	public Particles() { super("Particles", "Pick which particles show up", Category.RENDER); }

	/** @return true if this particle type should be hidden. */
	public boolean hides(ParticleType<?> t) {
		if (!isEnabled() || Atmosphere.spawning) return false;
		if (all.get()) return true;
		if (t == ParticleTypes.CRIT) return !crits.get();
		if (t == ParticleTypes.ENCHANTED_HIT) return !sharp.get();
		if (t == ParticleTypes.SWEEP_ATTACK) return !sweep.get();
		if (t == ParticleTypes.DAMAGE_INDICATOR) return !damage.get();
		if (t == ParticleTypes.EXPLOSION || t == ParticleTypes.EXPLOSION_EMITTER) {
			if (explosions.is("Hidden")) return true;
			if (explosions.is("Low detail") && t == ParticleTypes.EXPLOSION) return ++explosionCounter % Math.max(1, Math.round(100f / explosionAmount.getFloat())) != 0;
			return false;
		}
		if (t == ParticleTypes.ENTITY_EFFECT) return !potions.get();
		if (t == ParticleTypes.EFFECT || t == ParticleTypes.INSTANT_EFFECT || t == ParticleTypes.WITCH) return !splashPotions.get();
		if (t == ParticleTypes.TOTEM_OF_UNDYING) return !totem.get();
		if (t == ParticleTypes.SMOKE || t == ParticleTypes.LARGE_SMOKE || t == ParticleTypes.CAMPFIRE_COSY_SMOKE || t == ParticleTypes.CAMPFIRE_SIGNAL_SMOKE) return !smoke.get();
		if (t == ParticleTypes.RAIN || t == ParticleTypes.SPLASH || t == ParticleTypes.DRIPPING_WATER) return !weather.get();
		if (t == ParticleTypes.FIREWORK) return !fireworks.get();
		if (t == ParticleTypes.PORTAL) return !portal.get();
		if (t == ParticleTypes.BLOCK) return !blockBreak.get();
		return false;
	}

	public int hitMultiplier(ParticleType<?> t) {
		if (!isEnabled() || all.get()) return 1;
		return (t == ParticleTypes.CRIT || t == ParticleTypes.ENCHANTED_HIT) ? critMultiplier.getInt() : 1;
	}
}
