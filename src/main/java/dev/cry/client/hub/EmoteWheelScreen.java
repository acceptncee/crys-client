package dev.cry.client.hub;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.CryClient;
import dev.cry.client.cosmetics.Cosmetic;
import dev.cry.client.cosmetics.Emotes;
import dev.cry.client.gui.Theme;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.Txt;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Hold V, point at an emote, let go (or click). */
public class EmoteWheelScreen extends Screen {
	private List<Cosmetic> emotes;
	private int hovered = -1;

	public EmoteWheelScreen() { super(Component.literal("Emotes")); }

	@Override protected void init() { emotes = Emotes.owned(); }
	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		g.fill(0, 0, width, height, 0x50000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		int cx = width / 2, cy = height / 2, r = Math.min(80, Math.min(width, height) / 3);
		double dx = mx - cx, dy = my - cy;
		int n = Math.max(1, emotes.size());
		hovered = -1;
		if (dx * dx + dy * dy > 18 * 18 && !emotes.isEmpty()) {
			double ang = Math.atan2(dy, dx) + Math.PI / 2;
			if (ang < 0) ang += Math.PI * 2;
			hovered = (int) Math.floor((ang + Math.PI / n) / (Math.PI * 2 / n)) % n;
		}
		// ring
		for (int i = 0; i < 120; i++) {
			double t = i / 120.0 * Math.PI * 2;
			float x = cx + (float) (Math.cos(t) * r), y = cy + (float) (Math.sin(t) * r);
			dev.cry.client.gui.Ui.orb(g, x, y, 2.2f, 0x90B9A8FF);
		}
		for (int i = 0; i < emotes.size(); i++) {
			double t = i / (double) n * Math.PI * 2 - Math.PI / 2;
			int x = cx + (int) (Math.cos(t) * r), y = cy + (int) (Math.sin(t) * r);
			String name = emotes.get(i).name();
			int w = Txt.mw(name) + 14;
			boolean sel = i == hovered;
			float sk = dev.cry.client.gui.Ui.hover("wheel" + i, sel);
			if (sk > 0.01f) dev.cry.client.gui.Ui.glow(g, x - w / 2 + 4, y - 5, w - 8, 10, 24, ColorUtil.withAlpha(Theme.accentRaw(), Math.round(170 * sk)));
			dev.cry.client.gui.Ui.round(g, x - w / 2, y - 9, w, 18, 9, dev.cry.client.gui.Ui.mix(0xE0171328, Theme.accent(), sk));
			dev.cry.client.gui.Ui.ring(g, x - w / 2, y - 9, w, 18, 9, dev.cry.client.gui.Ui.mix(ColorUtil.withAlpha(Theme.accentRaw(), 120), 0xFFE4DBFF, sk));
			Txt.menu(g, name, x - Txt.mw(name) / 2, y - 4, 0xFFFFFFFF, false);
		}
		String mid = emotes.isEmpty() ? "No emotes yet" : hovered >= 0 ? emotes.get(hovered).name() : "Pick an emote";
		Txt.menu(g, mid, cx - Txt.mw(mid) / 2, cy - 4, emotes.isEmpty() ? Theme.textDim() : 0xFFFFFFFF, false);
		if (emotes.isEmpty()) {
			String s = "Buy some in the Cry Hub (H)";
			Txt.menu(g, s, cx - Txt.mw(s) / 2, cy + 8, Theme.textDim(), false);
		}
	}

	private void pick() {
		if (hovered >= 0 && hovered < emotes.size()) Emotes.play(emotes.get(hovered).id());
		minecraft.gui.setScreen(null);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) { pick(); return true; }
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean keyReleased(KeyEvent e) {
		if (CryClient.EMOTE_WHEEL != null && CryClient.EMOTE_WHEEL.matches(e)) { pick(); return true; }
		return super.keyReleased(e);
	}
}
