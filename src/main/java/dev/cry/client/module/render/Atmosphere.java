package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** Ambient particles floating around you (only on your screen). */
public class Atmosphere extends Module {
	public final ModeSetting type = add(new ModeSetting("Type", "What floats around you", "Fireflies",
		"Fireflies", "Snow", "Cherry petals", "Pale leaves", "White ash", "Dark ash", "Pink spores", "Crimson spores",
		"Warped spores", "Souls", "Sparkles", "Enchant glyphs", "Glow", "Custom color"));
	public final ColorSetting color = add(new ColorSetting("Color", "Color for Custom color", 0xFFB07CFF)).visibleWhen(() -> type.is("Custom color"));
	public final NumberSetting size = add(new NumberSetting("Dot size", "Size for Custom color", 1.0, 0.3, 4.0, 0.1)).visibleWhen(() -> type.is("Custom color"));
	public final NumberSetting amount = add(new NumberSetting("Amount", "Particles per second", 20, 1, 200, 1));
	public final NumberSetting radius = add(new NumberSetting("Radius", "How far around you they appear", 12, 3, 32, 1));
	public final NumberSetting height = add(new NumberSetting("Height", "How high above you they can spawn", 8, 1, 24, 1));
	public final NumberSetting drift = add(new NumberSetting("Drift", "How much they float around", 30, 0, 100, 5));
	public final BoolSetting nightOnly = add(new BoolSetting("Night only", "Only at night", false));
	public final BoolSetting skyOnly = add(new BoolSetting("Only outside", "Don't spawn inside caves/buildings", false));

	private float carry = 0;
	/** True while we're spawning, so the Particles module doesn't hide them. */
	public static boolean spawning = false;

	public Atmosphere() { super("Atmosphere", "Ambient particles around you: fireflies, snow, petals, ash and more", Category.RENDER); }

	private ParticleOptions options() {
		return switch (type.get()) {
			case "Snow" -> ParticleTypes.SNOWFLAKE;
			case "Cherry petals" -> ParticleTypes.CHERRY_LEAVES;
			case "Pale leaves" -> ParticleTypes.PALE_OAK_LEAVES;
			case "White ash" -> ParticleTypes.WHITE_ASH;
			case "Dark ash" -> ParticleTypes.ASH;
			case "Pink spores" -> ParticleTypes.SPORE_BLOSSOM_AIR;
			case "Crimson spores" -> ParticleTypes.CRIMSON_SPORE;
			case "Warped spores" -> ParticleTypes.WARPED_SPORE;
			case "Souls" -> ParticleTypes.SOUL;
			case "Sparkles" -> ParticleTypes.END_ROD;
			case "Enchant glyphs" -> ParticleTypes.ENCHANT;
			case "Glow" -> ParticleTypes.GLOW;
			case "Custom color" -> new DustParticleOptions(color.color() & 0xFFFFFF, size.getFloat());
			default -> ParticleTypes.FIREFLY;
		};
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.isPaused()) return;
		if (nightOnly.get()) {
			long t = Math.floorMod(mc.level.getOverworldClockTime(), 24000L);
			if (t < 12500 || t > 23500) return;
		}
		carry += amount.getFloat() / 20f;
		int n = (int) carry;
		carry -= n;
		RandomSource r = mc.level.getRandom();
		ParticleOptions opt = options();
		float rad = radius.getFloat(), h = height.getFloat(), d = drift.getFloat() / 100f * 0.05f;
		spawning = true;
		try {
			for (int i = 0; i < n; i++) {
				double x = mc.player.getX() + (r.nextDouble() * 2 - 1) * rad;
				double z = mc.player.getZ() + (r.nextDouble() * 2 - 1) * rad;
				double y = mc.player.getY() - 1 + r.nextDouble() * (h + 1);
				if (skyOnly.get() && !mc.level.canSeeSky(net.minecraft.core.BlockPos.containing(x, y, z))) continue;
				mc.particleEngine.createParticle(opt, x, y, z, (r.nextDouble() * 2 - 1) * d, (r.nextDouble() * 2 - 1) * d * 0.5, (r.nextDouble() * 2 - 1) * d);
			}
		} finally {
			spawning = false;
		}
	}
}
