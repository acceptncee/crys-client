package dev.cry.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.ModuleManager;
import dev.cry.client.config.ConfigManager;
import dev.cry.client.hud.HudManager;
import dev.cry.client.module.hud.HudModule;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Drag HUD elements to move them, scroll to resize, right-click for settings. */
public class HudEditorScreen extends Screen {
	private static final int SNAP = 4;
	private final @Nullable Screen parent;
	private @Nullable HudModule dragging;
	private int offX, offY;
	private boolean listOpen = true;
	private int snapLineX = -1, snapLineY = -1;

	public HudEditorScreen(@Nullable Screen parent) {
		super(Component.literal("HUD Editor"));
		this.parent = parent;
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void onClose() {
		ConfigManager.save();
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(0, 0, width, height, 0x40000000);
		if (ModuleManager.HUD_EDITOR.grid.get()) {
			for (int x = 0; x < width; x += 16) g.fill(x, 0, x + 1, height, 0x18FFFFFF);
			for (int y = 0; y < height; y += 16) g.fill(0, y, width, y + 1, 0x18FFFFFF);
		}
		g.fill(width / 2, 0, width / 2 + 1, height, 0x20FFFFFF);
		g.fill(0, height / 2, width, height / 2 + 1, 0x20FFFFFF);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		HudModule hovered = null;
		HudManager.layout(width, height);
		for (HudModule m : ModuleManager.hud()) {
			if (!m.isEnabled()) continue;
			HudManager.drawModule(g, m, true);
			int[] r = rect(m);
			boolean hov = dragging == m || (dragging == null && mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]);
			if (hov) hovered = m;
			Ui.ring(g, r[0] - 2, r[1] - 2, r[2] - r[0] + 4, r[3] - r[1] + 4, 4, hov ? Theme.accent() : 0x80FFFFFF);
		}
		if (snapLineX >= 0) g.fill(snapLineX, 0, snapLineX + 1, height, Theme.accent());
		if (snapLineY >= 0) g.fill(0, snapLineY, width, snapLineY + 1, Theme.accent());

		if (hovered != null) {
			String label = hovered.name + "  (" + Math.round(hovered.scale.get() * 100) + "%)";
			int[] r = rect(hovered);
			int ly = r[1] > 12 ? r[1] - 11 : r[3] + 2;
			g.fill(r[0] - 1, ly - 1, r[0] + dev.cry.client.util.Txt.mw(label) + 3, ly + 9, 0xC0000000);
			dev.cry.client.util.Txt.menu(g, label, r[0] + 1, ly, 0xFFFFFFFF, false);
		}

		drawList(g, mx, my);

		String hint = "Drag to move  |  Scroll to resize  |  Right-click for settings  |  Esc to go back";
		int hw = dev.cry.client.util.Txt.mw(hint);
		Ui.round(g, (width - hw) / 2 - 8, height - 18, hw + 16, 15, 7, 0xD0110E1B);
		dev.cry.client.util.Txt.menu(g, hint, (width - hw) / 2, height - 13, 0xFFCCCCDD, false);
	}

	private static final int LIST_W = 220, COL_W = 110;

	private void drawList(GuiGraphicsExtractor g, int mx, int my) {
		int x0 = listX(), y0 = listY(), w = LIST_W;
		List<HudModule> mods = ModuleManager.hud();
		int rows = (mods.size() + 1) / 2;
		int h = 16 + (listOpen ? rows * 12 + 2 : 0);
		Ui.card(g, x0, y0, w, h, 8, Theme.panel());
		Ui.roundTop(g, x0, y0, w, 16, 8, Theme.header());
		dev.cry.client.util.Txt.menu(g, "Elements " + (listOpen ? "-" : "+"), x0 + 6, y0 + 4, Theme.text(), false);
		if (!listOpen) return;
		for (int i = 0; i < mods.size(); i++) {
			HudModule m = mods.get(i);
			int cx = x0 + (i % 2) * COL_W, y = y0 + 17 + (i / 2) * 12;
			boolean hov = mx >= cx && mx < cx + COL_W && my >= y && my < y + 12;
			if (hov) Ui.round(g, cx + 2, y, COL_W - 4, 12, 4, Theme.rowHover());
			Ui.round(g, cx + 5, y + 2, 8, 8, 3, m.isEnabled() ? Theme.accent() : Theme.widget());
			dev.cry.client.util.Txt.menu(g, m.name, cx + 17, y + 2, m.isEnabled() ? Theme.text() : Theme.textDim(), false);
		}
	}

	private boolean clickList(int mx, int my) {
		int x0 = listX(), y0 = listY(), w = LIST_W;
		if (mx < x0 || mx >= x0 + w) return false;
		if (my >= y0 && my < y0 + 16) { listOpen = !listOpen; return true; }
		if (!listOpen || my < y0 + 17) return false;
		List<HudModule> mods = ModuleManager.hud();
		int idx = ((my - y0 - 17) / 12) * 2 + (mx - x0) / COL_W;
		if (idx >= 0 && idx < mods.size()) { mods.get(idx).toggle(); return true; }
		return false;
	}

	private int listX() { return width / 2 - LIST_W / 2; }
	private int listY() { return Math.max(24, height / 2 - 70); }

	private int[] rect(HudModule m) {
		int[] p = HudManager.screenPos(width, height, m);
		float s = m.scale.getFloat();
		return new int[] { p[0], p[1], p[0] + Math.round(m.width * s), p[1] + Math.round(m.height * s) };
	}

	private @Nullable HudModule at(int mx, int my) {
		List<HudModule> mods = ModuleManager.hud();
		for (int i = mods.size() - 1; i >= 0; i--) {
			HudModule m = mods.get(i);
			if (!m.isEnabled()) continue;
			int[] r = rect(m);
			if (mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3]) return m;
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		int mx = (int) e.x(), my = (int) e.y();
		if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && clickList(mx, my)) return true;
		HudModule m = at(mx, my);
		if (m == null) return super.mouseClicked(e, doubleClick);
		if (e.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			minecraft.gui.setScreen(ClickGuiScreen.openFor(this, m));
			return true;
		}
		int[] r = rect(m);
		dragging = m;
		offX = mx - r[0];
		offY = my - r[1];
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(e, dx, dy);
		int[] r = rect(dragging);
		int w = r[2] - r[0], h = r[3] - r[1];
		int nx = (int) e.x() - offX, ny = (int) e.y() - offY;
		snapLineX = snapLineY = -1;
		if (ModuleManager.HUD_EDITOR.snap.get()) {
			int[] sx = snap(nx, w, width, true);
			int[] sy = snap(ny, h, height, false);
			nx = sx[0]; snapLineX = sx[1];
			ny = sy[0]; snapLineY = sy[1];
		}
		nx = Math.max(0, Math.min(width - w, nx));
		ny = Math.max(0, Math.min(height - h, ny));
		dragging.moved = true;
		dragging.x = nx / (float) width;
		dragging.y = ny / (float) height;
		return true;
	}

	/** Snap to screen edges, center, and other elements' edges. Returns {pos, guideLine or -1}. */
	private int[] snap(int pos, int size, int screen, boolean horizontal) {
		int[] targets = new int[] { 0, screen / 2, screen };
		for (int t : targets) {
			if (Math.abs(pos - t) < SNAP) return new int[] { t, t };
			if (Math.abs(pos + size - t) < SNAP) return new int[] { t - size, t };
			if (Math.abs(pos + size / 2 - t) < SNAP) return new int[] { t - size / 2, t };
		}
		for (HudModule o : ModuleManager.hud()) {
			if (o == dragging || !o.isEnabled()) continue;
			int[] r = rect(o);
			int a = horizontal ? r[0] : r[1], b = horizontal ? r[2] : r[3];
			for (int t : new int[] { a, b }) {
				if (Math.abs(pos - t) < SNAP) return new int[] { t, t };
				if (Math.abs(pos + size - t) < SNAP) return new int[] { t - size, t };
			}
		}
		return new int[] { pos, -1 };
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		dragging = null;
		snapLineX = snapLineY = -1;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		HudModule m = at((int) x, (int) y);
		if (m != null) {
			m.scale.set(m.scale.get() + Math.signum(sy) * 0.05);
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (e.key() == InputConstants.KEY_ESCAPE) { onClose(); return true; }
		return super.keyPressed(e);
	}
}
