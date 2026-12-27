package dev.cry.client.gui;

import dev.cry.client.ModuleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Smooth open animations for Cry menus (Fade, Slide, Zoom, Pop, Drop). Call begin() before drawing and end() after. */
public final class ScreenAnim {
	private ScreenAnim() {}

	/** 0..1 progress since the screen opened. */
	public static float progress(long openedAt) {
		var c = ModuleManager.CLICK_GUI;
		if (c == null || !c.animations.get()) return 1f;
		return Math.min(1f, (System.currentTimeMillis() - openedAt) / (float) c.animSpeed.get().doubleValue());
	}

	private static float easeOut(float t) { return 1f - (float) Math.pow(1f - t, 3); }

	/** Overshoots a little past 1 then settles: the "pop". */
	private static float easeBack(float t) {
		float c1 = 1.70158f, c3 = c1 + 1;
		return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
	}

	/** Applies the transform and sets Theme.alpha. Returns true if a matrix was pushed (pass it to end()). */
	public static boolean begin(GuiGraphicsExtractor g, long openedAt, int w, int h) {
		float t = progress(openedAt);
		Theme.alpha = Math.max(0.02f, easeOut(Math.min(1f, t * 1.4f)));
		if (t >= 1f) return false;
		String mode = ModuleManager.CLICK_GUI.openAnim.get();
		g.pose().pushMatrix();
		switch (mode) {
			case "Slide" -> g.pose().translate(0, (1f - easeOut(t)) * 28f);
			case "Drop" -> g.pose().translate(0, -(1f - easeOut(t)) * 36f);
			case "Zoom" -> { float s = 0.9f + 0.1f * easeOut(t); g.pose().translate(w / 2f, h / 2f); g.pose().scale(s, s); g.pose().translate(-w / 2f, -h / 2f); }
			case "Pop" -> { float s = 0.86f + 0.14f * easeBack(t); g.pose().translate(w / 2f, h / 2f); g.pose().scale(s, s); g.pose().translate(-w / 2f, -h / 2f); }
			default -> { }
		}
		return true;
	}

	public static void end(GuiGraphicsExtractor g, boolean pushed) {
		if (pushed) g.pose().popMatrix();
		Theme.alpha = 1f;
	}
}
