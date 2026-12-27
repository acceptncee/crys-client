package dev.cry.client.waypoint;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.gui.Theme;
import dev.cry.client.util.Txt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Add / rename / recolor / hide / delete waypoints. */
public class WaypointScreen extends Screen {
	private static final int W = 340, ROW = 18;
	private final @Nullable Screen parent;
	private String newName = "";
	private boolean nameFocused = true;
	private @Nullable Waypoint renaming;
	private String renameText = "";
	private int scroll = 0;
	private final List<Hit> hits = new ArrayList<>();

	record Hit(int x0, int y0, int x1, int y1, int button, Runnable action) {}

	public WaypointScreen(@Nullable Screen parent) {
		super(Component.literal("Waypoints"));
		this.parent = parent;
	}

	@Override public boolean isPauseScreen() { return false; }
	@Override public void added() { super.added(); minecraft.textInputManager().startTextInput(this); }
	@Override public void removed() { minecraft.textInputManager().stopTextInput(this); super.removed(); }
	@Override public void onClose() { commitRename(); WaypointManager.save(); minecraft.gui.setScreen(parent); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		extractBlurredBackground(g);
		g.fill(0, 0, width, height, Theme.dim());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		hits.clear();
		int x0 = (width - W) / 2, x1 = x0 + W, y0 = 20;
		int listTop = y0 + 50, listBottom = height - 30;
		dev.cry.client.gui.Ui.card(g, x0, y0, x1 - x0, listBottom + 6 - y0, 9, Theme.panelOpaque());
		dev.cry.client.gui.Ui.roundTop(g, x0, y0, x1 - x0, 18, 9, Theme.header());
		Txt.menu(g, "Waypoints", x0 + 8, y0 + 5, Theme.text(), false);
		String here = WaypointManager.dimension().replace("minecraft:", "");
		Txt.menu(g, here, x1 - 8 - Txt.mw(here), y0 + 5, Theme.textDim(), false);

		// new waypoint row
		int by = y0 + 24;
		dev.cry.client.gui.Ui.round(g, x0 + 8, by, W - 104, 16, 5, Theme.widget());
		dev.cry.client.gui.Ui.ring(g, x0 + 8, by, W - 104, 16, 5, nameFocused ? Theme.accent() : 0x24FFFFFF);
		String shown = newName.isEmpty() && !nameFocused ? "Name (optional)" : newName + (nameFocused && blink() ? "_" : "");
		Txt.menu(g, Txt.fitMenu(shown, W - 112), x0 + 12, by + 4, newName.isEmpty() && !nameFocused ? Theme.textDim() : Theme.text(), false);
		hits.add(new Hit(x0 + 8, by, x1 - 96, by + 16, -1, () -> { commitRename(); nameFocused = true; }));
		boolean hov = in(mx, my, x1 - 90, by, x1 - 8, by + 16);
		dev.cry.client.gui.Ui.round(g, x1 - 90, by, 82, 16, 5, dev.cry.client.gui.Ui.mix(Theme.accentDim(), Theme.accent(), dev.cry.client.gui.Ui.hover("wpAdd", hov)));
		Txt.menu(g, "+ Add here", x1 - 49 - Txt.mw("+ Add here") / 2, by + 4, Theme.text(), false);
		hits.add(new Hit(x1 - 90, by, x1 - 8, by + 16, -1, this::addHere));

		List<Waypoint> list = WaypointManager.all();
		int maxScroll = Math.max(0, list.size() * ROW - (listBottom - listTop));
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		if (list.isEmpty()) Txt.menu(g, "No waypoints yet. Press B in game or use Add here.", x0 + 10, listTop + 6, Theme.textDim(), false);

		g.enableScissor(x0, listTop, x1, listBottom);
		int y = listTop - scroll;
		String dim = WaypointManager.dimension();
		for (Waypoint w : new ArrayList<>(list)) {
			int ry = y;
			y += ROW;
			if (ry + ROW < listTop || ry > listBottom) continue;
			boolean rh = in(mx, my, x0, ry, x1, ry + ROW) && my >= listTop && my < listBottom;
			if (rh) dev.cry.client.gui.Ui.round(g, x0 + 4, ry, x1 - x0 - 8, ROW, 5, 0x14FFFFFF);
			// color swatch (click = next color)
			dev.cry.client.gui.Ui.glow(g, x0 + 10, ry + 6, 6, 6, 8, dev.cry.client.util.ColorUtil.withAlpha(w.color, 110));
			dev.cry.client.gui.Ui.round(g, x0 + 8, ry + 4, 10, 10, 5, w.color | 0xFF000000);
			hitIn(x0 + 6, ry, x0 + 20, ry + ROW, listTop, listBottom, () -> nextColor(w));
			// name (click = rename)
			int nameX = x0 + 26;
			if (renaming == w) {
				dev.cry.client.gui.Ui.round(g, nameX - 2, ry + 2, 112, 14, 4, Theme.widget());
				dev.cry.client.gui.Ui.ring(g, nameX - 2, ry + 2, 112, 14, 4, Theme.accent());
				Txt.menu(g, Txt.fitMenu(renameText + (blink() ? "_" : ""), 106), nameX, ry + 5, Theme.text(), false);
			} else {
				Txt.menu(g, Txt.fitMenu(w.name, 108), nameX, ry + 5, w.visible ? Theme.text() : Theme.textDim(), false);
			}
			hitIn(nameX - 2, ry, nameX + 110, ry + ROW, listTop, listBottom, () -> { commitRename(); renaming = w; renameText = w.name; nameFocused = false; });
			// coords + distance
			String coords = w.x + ", " + w.y + ", " + w.z;
			Txt.menu(g, coords, x0 + 142, ry + 5, Theme.textDim(), false);
			String dist = w.dimension.equals(dim) && minecraft.player != null
				? (int) Math.sqrt(minecraft.player.blockPosition().distSqr(new net.minecraft.core.BlockPos(w.x, w.y, w.z))) + "m"
				: w.dimension.replace("minecraft:", "");
			Txt.menu(g, dist, x1 - 64 - Txt.mw(dist), ry + 5, Theme.textDim(), false);
			// visible toggle
			int ex = x1 - 56;
			dev.cry.client.gui.Ui.round(g, ex, ry + 5, 16, 8, 4, w.visible ? Theme.accent() : Theme.widget());
			int knob = w.visible ? ex + 8 : ex;
			dev.cry.client.gui.Ui.round(g, knob + 1, ry + 6, 6, 6, 3, 0xFFFFFFFF);
			hitIn(ex - 2, ry, ex + 18, ry + ROW, listTop, listBottom, () -> { w.visible = !w.visible; WaypointManager.save(); });
			// delete
			boolean dh = in(mx, my, x1 - 30, ry, x1 - 8, ry + ROW);
			Txt.menu(g, "x", x1 - 22, ry + 4, dh ? 0xFFFF5555 : Theme.textDim(), false);
			hitIn(x1 - 30, ry, x1 - 8, ry + ROW, listTop, listBottom, () -> { if (renaming == w) renaming = null; WaypointManager.remove(w); });
		}
		g.disableScissor();
		String hint = "Click color to change  |  Click name to rename  |  Enter to save  |  Esc to close";
		Txt.menu(g, Txt.fitMenu(hint, W - 10), (width - Math.min(W - 10, Txt.mw(hint))) / 2, listBottom + 12, Theme.textDim(), false);
	}

	private void hitIn(int x0, int y0, int x1, int y1, int clipTop, int clipBottom, Runnable r) {
		int a = Math.max(y0, clipTop), b = Math.min(y1, clipBottom);
		if (b > a) hits.add(new Hit(x0, a, x1, b, -1, r));
	}

	private void addHere() {
		commitRename();
		Waypoint w = WaypointManager.addHere(newName);
		if (w != null) newName = "";
	}

	private void nextColor(Waypoint w) {
		int[] c = WaypointManager.COLORS;
		int i = 0;
		for (int k = 0; k < c.length; k++) if (c[k] == (w.color | 0xFF000000)) i = k;
		w.color = c[(i + 1) % c.length];
		WaypointManager.save();
	}

	private void commitRename() {
		if (renaming != null) {
			if (!renameText.isBlank()) renaming.name = renameText.trim();
			renaming = null;
			WaypointManager.save();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		int mx = (int) e.x(), my = (int) e.y();
		nameFocused = false;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (in(mx, my, h.x0, h.y0, h.x1, h.y1)) { h.action.run(); return true; }
		}
		commitRename();
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll -= (int) (sy * ROW);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (renaming != null) {
			if (k == InputConstants.KEY_BACKSPACE) { if (!renameText.isEmpty()) renameText = renameText.substring(0, renameText.length() - 1); return true; }
			if (k == InputConstants.KEY_RETURN) { commitRename(); return true; }
			if (k == InputConstants.KEY_ESCAPE) { renaming = null; return true; }
			return true;
		}
		if (nameFocused) {
			if (k == InputConstants.KEY_BACKSPACE) { if (!newName.isEmpty()) newName = newName.substring(0, newName.length() - 1); return true; }
			if (k == InputConstants.KEY_RETURN) { addHere(); return true; }
		}
		return super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		if (!e.isAllowedChatCharacter()) return false;
		if (renaming != null) { if (renameText.length() < 32) renameText += e.codepointAsString(); return true; }
		if (nameFocused) { if (newName.length() < 32) newName += e.codepointAsString(); return true; }
		return false;
	}

	private static boolean in(int mx, int my, int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }
	private static boolean blink() { return (System.currentTimeMillis() / 500) % 2 == 0; }
}
