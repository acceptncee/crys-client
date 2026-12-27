package dev.cry.client.hud;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.LowHealth;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class LowHealthRenderer {
	private LowHealthRenderer() {}

	public static void render(GuiGraphicsExtractor g, DeltaTracker d) {
		LowHealth m = ModuleManager.LOW_HEALTH;
		Minecraft mc = Minecraft.getInstance();
		if (!ModuleManager.on(m) || mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return;
		float hearts = mc.player.getHealth() / 2f;
		if (hearts > m.hearts.getFloat() || hearts <= 0) return;
		float strength = 1f - hearts / (m.hearts.getFloat() + 0.5f) * 0.6f;
		if (m.pulse.get()) strength *= 0.7f + 0.3f * (float) Math.sin(System.currentTimeMillis() / 180.0);
		int base = m.color.color();
		int a = (int) (((base >>> 24) & 255) * Math.max(0, Math.min(1, strength)));
		int rgb = base & 0xFFFFFF;
		int w = g.guiWidth(), h = g.guiHeight(), edge = Math.max(20, Math.min(w, h) / 6);
		int steps = 12;
		for (int i = 0; i < steps; i++) {
			int alpha = a * (steps - i) / steps / 3;
			int c = alpha << 24 | rgb;
			int o = i * edge / steps, o2 = (i + 1) * edge / steps;
			g.fill(0, o, w, o2, c);
			g.fill(0, h - o2, w, h - o, c);
			g.fill(o, o2, o2, h - o2, c);
			g.fill(w - o2, o2, w - o, h - o2, c);
		}
	}
}
