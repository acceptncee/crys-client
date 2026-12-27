package dev.cry.client.module.render;

import dev.cry.client.ModuleManager;
import dev.cry.client.util.Txt;
import dev.cry.client.waypoint.WaypointRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** Draws the floating damage numbers on the HUD layer. */
public final class DamageNumbersRenderer {
	private DamageNumbersRenderer() {}

	// SkyBlock crit gradient: white -> yellow -> gold -> red
	private static final int[] CRIT = { 0xFFFFFF, 0xFFFF55, 0xFFAA00, 0xFF5555 };

	public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		DamageNumbers mod = ModuleManager.get(DamageNumbers.class);
		if (!ModuleManager.on(mod) || mc.player == null || mc.gui.hud.isHidden() || mod.pops.isEmpty()) return;
		var cam = mc.gameRenderer.mainCamera();
		if (!cam.isInitialized()) return;
		long now = System.currentTimeMillis();
		float life = (float) (mod.duration.get() * 1000);
		boolean term = mod.style.is("Terminal");
		int sw = g.guiWidth(), sh = g.guiHeight();
		for (DamageNumbers.Pop p : mod.pops) {
			float age = (now - p.born()) / life;
			if (age >= 1) continue;
			// float up and slightly sideways, slowing down
			float rise = (1 - (1 - age) * (1 - age)) * 0.9f;
			double wx = p.pos().x + p.drift() * age, wy = p.pos().y + rise, wz = p.pos().z;
			float[] s = WaypointRenderer.project(mc, cam, wx, wy, wz, sw, sh);
			if (s == null || s[2] < 0.5f) continue;
			double dist = cam.position().distanceTo(new net.minecraft.world.phys.Vec3(wx, wy, wz));
			// pop in (overshoot) then shrink a touch
			float pop = age < 0.12f ? 0.4f + (age / 0.12f) * 0.9f : 1.3f - Math.min(0.3f, (age - 0.12f) * 0.6f);
			float size = (float) (mod.scale.get() * Math.max(0.55, Math.min(1.6, 6.0 / Math.max(1.5, dist)))) * pop * (p.crit() ? 1.2f : 1f) * (term ? 0.75f : 1.35f);
			int alpha = age > 0.7f ? (int) (255 * (1 - (age - 0.7f) / 0.3f)) : 255;
			if (alpha < 8) continue;
			Component c = build(p, term, now, alpha);
			int w = mc.font.width(c);
			g.pose().pushMatrix();
			g.pose().translate(s[0], s[1]);
			g.pose().scale(size, size);
			if (term) {
				g.fill(-w / 2 - 3, -2, w / 2 + 3, 10, (Math.min(alpha, 170) << 24) | 0x05070A);
				g.fill(-w / 2 - 3, -2, -w / 2 - 2, 10, (alpha << 24) | 0x3BFF7A);
			}
			g.text(mc.font, c, -w / 2, 0, (alpha << 24) | 0xFFFFFF, true);
			g.pose().popMatrix();
		}
	}

	private static Component build(DamageNumbers.Pop p, boolean term, long now, int alpha) {
		if (term) {
			Style mono = Txt.style("JetBrains Mono");
			MutableComponent c = Component.empty();
			String t = p.text();
			int dollar = t.indexOf("$ ") == 0 ? 2 : 0;
			int dmgAt = t.lastIndexOf("  -");
			c.append(Component.literal(t.substring(0, dollar)).withStyle(mono.withColor(0x3BFF7A)));
			c.append(Component.literal(t.substring(dollar, dmgAt < 0 ? t.length() : dmgAt)).withStyle(mono.withColor(0xE8E8F0)));
			if (dmgAt >= 0) c.append(Component.literal(t.substring(dmgAt)).withStyle(mono.withColor(p.crit() ? 0xFFAA00 : 0xFF5A5A)));
			return c;
		}
		if (!p.crit()) return Component.literal(p.text()).withStyle(Style.EMPTY.withColor(0xE6E6E6).withBold(true));
		// crit: each character steps through the gradient, shifting over time like SkyBlock
		MutableComponent c = Component.empty();
		String t = p.text();
		int shift = (int) ((now / 80) % CRIT.length);
		for (int i = 0; i < t.length(); i++)
			c.append(Component.literal(String.valueOf(t.charAt(i))).withStyle(Style.EMPTY.withBold(true).withColor(TextColor.fromRgb(CRIT[(i + shift) % CRIT.length]))));
		return c;
	}
}
