package dev.cry.client.hud;

import dev.cry.client.ModuleManager;
import dev.cry.client.gui.HudEditorScreen;
import dev.cry.client.module.hud.HudModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudManager {
	private HudManager() {}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		dev.cry.client.util.ClickCounter.update();
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.hud.isHidden() || mc.gui.screen() instanceof HudEditorScreen) return;
		if (mc.getDebugOverlay().showDebugScreen()) return;
		layout(g.guiWidth(), g.guiHeight());
		for (HudModule m : ModuleManager.hud()) if (m.isEnabled()) drawModule(g, m, false);
	}

	private static final java.util.Map<HudModule, int[]> AUTO = new java.util.HashMap<>();

	/** Places every element the player hasn't moved: info lines stack top-left, others use their own default. */
	public static void layout(int sw, int sh) {
		int y = 2;
		java.util.List<HudModule> order = new java.util.ArrayList<>(ModuleManager.hud());
		order.sort(java.util.Comparator.comparingInt(m -> m instanceof dev.cry.client.module.hud.PotionHud ? 1 : 0));
		for (HudModule m : order) {
			if (!m.isEnabled() || m.moved) continue;
			float s = m.scale.getFloat();
			int w = Math.round(m.width * s), h = Math.round(m.height * s);
			if (m.leftStack) {
				if (m instanceof dev.cry.client.module.hud.PotionHud) y += 4;
				AUTO.put(m, new int[] { 2, y });
				y += h + 2 + (m.background.get() ? 3 : 0);
			} else {
				AUTO.put(m, m.autoPos(sw, sh, w, h));
			}
		}
	}

	public static void drawModule(GuiGraphicsExtractor g, HudModule m, boolean editing) {
		float s = m.scale.getFloat();
		int[] p = screenPos(g.guiWidth(), g.guiHeight(), m);
		g.pose().pushMatrix();
		g.pose().translate(p[0], p[1]);
		g.pose().scale(s, s);
		try {
			m.draw(g, editing);
		} catch (Exception e) {
			// never crash the game because of a HUD element
		}
		g.pose().popMatrix();
	}

	/** Top-left in GUI pixels, clamped to stay on screen. */
	public static int[] screenPos(int sw, int sh, HudModule m) {
		float s = m.scale.getFloat();
		int w = Math.round(m.width * s), h = Math.round(m.height * s);
		int x, y;
		int[] auto = m.moved ? null : AUTO.get(m);
		if (auto != null) { x = auto[0]; y = auto[1]; }
		else { x = Math.round(m.x * sw); y = Math.round(m.y * sh); }
		x = Math.max(0, Math.min(sw - w, x));
		y = Math.max(0, Math.min(sh - h, y));
		return new int[] { x, y };
	}

	public static void resetPositions() {
		for (HudModule m : ModuleManager.hud()) { m.x = m.defaultX; m.y = m.defaultY; m.moved = false; m.scale.reset(); }
	}
}
