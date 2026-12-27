package dev.cry.client.hub;

import dev.cry.client.gui.Theme;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.Txt;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Little slide-in cards at the top of the screen ("Quest complete! +75 Tears"). */
public final class Notifications {
	private record Note(String title, String sub, long start) {}
	private static final Deque<Note> queue = new ArrayDeque<>();
	private static Note current;
	private static final long SHOW = 3500;

	private Notifications() {}

	public static void push(String title, String sub) {
		queue.add(new Note(title, sub, 0));
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker d) {
		long now = System.currentTimeMillis();
		if (current == null || now - current.start > SHOW) {
			Note n = queue.poll();
			current = n == null ? null : new Note(n.title, n.sub, now);
			if (current != null) {
				Minecraft mc = Minecraft.getInstance();
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4F, 0.6F));
			}
		}
		if (current == null) return;
		float t = (now - current.start) / (float) SHOW;
		float in = Math.min(1f, t * 8f), out = Math.min(1f, (1f - t) * 8f);
		float vis = Math.min(in, out);
		int w = Math.max(Txt.mw(current.title), Txt.mw(current.sub)) + 34, h = 28;
		int x = (g.guiWidth() - w) / 2, y = Math.round(-h + (h + 6) * vis);
		int a = Math.round(vis * 235);
		dev.cry.client.gui.Ui.glow(g, x + 4, y + 4, w - 8, h - 8, 22, ColorUtil.withAlpha(Theme.accentRaw(), a * 90 / 255));
		dev.cry.client.gui.Ui.round(g, x, y, w, h, 9, (a << 24) | 0x110E1B);
		dev.cry.client.gui.Ui.ring(g, x, y, w, h, 9, ColorUtil.withAlpha(Theme.accentRaw(), a * 150 / 255));
		drawTear(g, x + 9, y + 8, ColorUtil.withAlpha(0x6FC8FF, a));
		Txt.menu(g, current.title, x + 24, y + 5, ColorUtil.withAlpha(0xFFFFFF, Math.max(5, a)), false);
		Txt.menu(g, current.sub, x + 24, y + 16, ColorUtil.withAlpha(0x8FD8FF, Math.max(5, a)), false);
	}

	/** A small water-drop icon (8x12). */
	public static void drawTear(GuiGraphicsExtractor g, int x, int y, int col) {
		int[] widths = { 1, 1, 2, 3, 4, 5, 6, 6, 6, 6, 5, 3 };
		for (int i = 0; i < widths.length; i++) {
			int w = widths[i];
			g.fill(x + 3 - w / 2, y + i, x + 3 - w / 2 + w, y + i + 1, col);
		}
		g.fill(x + 1, y + 7, x + 2, y + 9, ColorUtil.withAlpha(0xFFFFFF, (col >>> 24) * 2 / 3));
	}
}
