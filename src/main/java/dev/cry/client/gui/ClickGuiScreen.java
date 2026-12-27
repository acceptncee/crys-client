package dev.cry.client.gui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.CryClient;
import dev.cry.client.ModuleManager;
import dev.cry.client.config.ConfigManager;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.Txt;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Meteor / Megahack style menu. Category panels with module toggles.
 * Left click = toggle, right click = open that module's config window.
 */
public class ClickGuiScreen extends Screen {
	static final int PANEL_W = 122, HEADER_H = 19, ROW_H = 15;
	static final int WIN_W = 204, WIN_ROW = 18;

	private final @Nullable Screen parent;
	private final List<Panel> panels = new ArrayList<>();
	private final List<Region> regions = new ArrayList<>();
	private long openedAt = System.currentTimeMillis(), winOpenedAt = 0;
	private @Nullable Intro intro;
	private boolean revealed = false;

	// dragging state
	private @Nullable Panel draggingPanel;
	private boolean draggingWindow;
	private int dragOffX, dragOffY;
	private @Nullable SliderDrag activeSlider;

	// config window
	private @Nullable Module openModule;
	private int winX = -1, winY = -1, winScroll = 0, winContentH = 0;
	private @Nullable ColorSetting expandedColor;

	// text input
	private @Nullable TextSetting focusedText;
	private @Nullable KeySetting listeningKey;
	private boolean listeningModuleBind;
	private String search = "";
	private boolean renamingProfile = false;
	private String profileText = "";
	private boolean searchFocused = false;

	private @Nullable String tooltip;
	private int[] winRect = null;

	public ClickGuiScreen(@Nullable Screen parent) {
		super(Component.literal(CryClient.NAME));
		this.parent = parent;
	}

	/** Opens the menu with the 3D intro first (if it's turned on). */
	public static ClickGuiScreen withIntro(@Nullable Screen parent) {
		ClickGuiScreen s = new ClickGuiScreen(parent);
		s.intro = Intro.start();
		return s;
	}

	/** Opens the menu with a module's config window already open (used by the HUD editor). */
	public static ClickGuiScreen openFor(@Nullable Screen parent, Module m) {
		ClickGuiScreen s = new ClickGuiScreen(parent);
		s.openModule = m;
		return s;
	}

	/** The menu picks its own scale so it always has room, whatever the GUI scale is. 1 = same as the game. */
	private float k = 1;

	private void pickScale() {
		var w = minecraft.getWindow();
		int gs = Math.max(1, w.getGuiScale()), use = gs;
		if (ModuleManager.CLICK_GUI.size.is("Auto")) while (use > 1 && (w.getWidth() / use < 600 || w.getHeight() / use < 330)) use--;
		else if (ModuleManager.CLICK_GUI.size.is("Smaller")) use = Math.max(1, gs - 1);
		k = use / (float) gs;
		width = Math.round(w.getGuiScaledWidth() / k);
		height = Math.round(w.getGuiScaledHeight() / k);
	}

	@Override
	protected void init() {
		pickScale();
		panels.clear();
		int cols = Math.max(1, (width - 8) / (PANEL_W + 7));
		int left = Math.max(8, (width - (Math.min(cols, Category.values().length) * (PANEL_W + 7) - 7)) / 2);
		int[] colH = new int[cols];
		List<List<Panel>> stacks = new ArrayList<>();
		for (int i = 0; i < cols; i++) stacks.add(new ArrayList<>());
		for (Category c : Category.values()) {
			Panel p = new Panel(c, 0, 0);
			JsonObject st = ConfigManager.guiState.has(c.name()) ? ConfigManager.guiState.getAsJsonObject(c.name()) : null;
			if (st != null) {
				p.collapsed = st.has("collapsed") && st.get("collapsed").getAsBoolean();
				// positions saved before 1.8 were for the old panel sizes
				if (st.has("v") && st.has("moved") && st.get("moved").getAsBoolean()) {
					p.moved = true;
					p.x = Math.max(0, Math.min(width - PANEL_W, st.get("x").getAsInt()));
					p.y = Math.max(0, Math.min(height - HEADER_H, st.get("y").getAsInt()));
				}
			}
			if (!p.moved) {
				// drop each panel into the shortest column
				int best = 0;
				for (int i = 1; i < cols; i++) if (colH[i] < colH[best]) best = i;
				p.x = left + best * (PANEL_W + 7);
				p.need = ModuleManager.byCategory(c).size() * ROW_H + 6;
				colH[best] += HEADER_H + p.need + 8;
				stacks.get(best).add(p);
			}
			panels.add(p);
		}
		// share the height of each column so every panel is on screen (long ones scroll)
		for (List<Panel> st : stacks) {
			int room = height - 34 - 32 - st.size() * HEADER_H - Math.max(0, st.size() - 1) * 8;
			List<Panel> rest = new ArrayList<>(st);
			rest.sort(java.util.Comparator.comparingInt(q -> q.need));
			for (int i = 0; i < rest.size(); i++) {
				Panel q = rest.get(i);
				q.cap = Math.min(q.need, Math.max(ROW_H * 2 + 6, room / (rest.size() - i)));
				room -= q.cap;
			}
			int y = 34;
			for (Panel q : st) { q.y = y; y += HEADER_H + q.cap + 8; }
		}
		if (winX < 0) { winX = Math.max(0, width - WIN_W - 10); winY = 34; }
		winX = Math.min(winX, Math.max(0, width - WIN_W));
		winY = Math.min(winY, Math.max(0, height - 120));
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public void added() {
		super.added();
		// 26.x (SDL3) only delivers typed characters while text input is on
		minecraft.textInputManager().startTextInput(this);
	}

	@Override
	public void removed() {
		minecraft.textInputManager().stopTextInput(this);
		if (intro != null) { intro.stop(); intro = null; }
		super.removed();
	}

	@Override
	public void onClose() {
		savePanels();
		ConfigManager.save();
		minecraft.gui.setScreen(parent);
	}

	private void savePanels() {
		for (Panel p : panels) {
			JsonObject o = new JsonObject();
			o.addProperty("x", p.x);
			o.addProperty("y", p.y);
			o.addProperty("collapsed", p.collapsed);
			o.addProperty("moved", p.moved);
			o.addProperty("v", 2);
			ConfigManager.guiState.add(p.category.name(), o);
		}
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (intro != null && !intro.revealing()) return;
		if (minecraft.level == null && parent instanceof dev.cry.client.menu.CryTitleScreen t) {
			// keep the title screen's scene alive behind the menu
			t.backdropOnly = ModuleManager.CLICK_GUI.ghostHands.get() > 0;
			t.extractBackground(g, mouseX, mouseY, a);
			t.backdropOnly = false;
			if (ModuleManager.CLICK_GUI.blur.get() && !t.blurred) { g.nextStratum(); g.blurBeforeThisStratum(); } // only one blur per frame is allowed
		} else if (ModuleManager.CLICK_GUI.blur.get()) extractBlurredBackground(g);
		g.fill(0, 0, width, height, Theme.dim());
	}

	private final Scene3D ghost = new Scene3D();
	/** Tests set this to look at an exact moment (seconds since the menu appeared). */
	public static float ghostTime = -1;

	/** Two faint orb hands circling the tear, glowing faintly through the panels. */
	private void drawGhost(GuiGraphicsExtractor g) {
		float strength = ModuleManager.CLICK_GUI.ghostHands.getFloat() / 100f;
		if (strength <= 0) return;
		boolean anim = ModuleManager.CLICK_GUI.animations.get();
		float t = ghostTime >= 0 ? ghostTime : intro != null && !revealed ? 0 : (System.currentTimeMillis() - openedAt) / 1000f;
		if (!anim) t = 20;
		ghost.time = t;
		ghost.form = anim ? t * 0.9f : 10;
		ghost.alpha = strength * 0.85f * (anim ? Scene3D.smooth(t / 0.9f) : 1);
		ghost.drop = Scene3D.smooth((t - 0.2f) / 0.8f);
		ghost.light = 0.85f + 0.15f * (float) Math.sin(t * 1.3f);
		// one lap takes about 26 seconds, starting from the pose the intro ends on
		ghost.spin = -0.24f * (t - 1.2f * (1 - (float) Math.exp(-t / 1.2f)));
		ghost.curl = 0.90f + 0.08f * (float) Math.sin(t * 0.55f);
		ghost.apart = 0.10f + 0.05f * (float) Math.sin(t * 0.7f);
		ghost.dist = 1.22f;
		ghost.armLength = 1.35f;
		ghost.yaw = 7 * (float) Math.sin(t * 0.21f);
		float c = t % 6.5f;
		ghost.wave = t > 6.5f && c < 1.8f ? c * 1.5f : -1;
		ghost.waveStrength = 0.6f;
		g.pose().pushMatrix();
		g.pose().scale(1 / k, 1 / k);
		ghost.ghost(g, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
		g.pose().popMatrix();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (intro != null) {
			if (!intro.revealing()) { intro.draw(g, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight()); return; }
			if (!revealed) { revealed = true; openedAt = System.currentTimeMillis(); }
		}
		g.pose().pushMatrix();
		g.pose().scale(k, k);
		mx = Math.round(mx / k); my = Math.round(my / k);
		boolean pushed = ScreenAnim.begin(g, openedAt, width, height);
		regions.clear();
		tooltip = null;

		drawTopBar(g, mx, my);
		int pmx = mx, pmy = my;
		if (openModule != null && winRect != null && in(mx, my, winRect[0], winRect[1], winRect[2], winRect[3])) { pmx = -1000; pmy = -1000; }
		for (Panel p : panels) drawPanel(g, p, pmx, pmy);
		// shines through the panels, but stays under an open settings window
		g.nextStratum();
		drawGhost(g);
		g.nextStratum();
		if (openModule != null) drawWindow(g, openModule, mx, my);
		g.nextStratum();
		drawBottomBar(g, mx, my);

		String tip = tooltipFlash != null && System.currentTimeMillis() < tooltipFlashUntil ? tooltipFlash
				: ModuleManager.CLICK_GUI.descriptions.get() && draggingPanel == null && !draggingWindow && activeSlider == null ? tooltip : null;
		drawTooltip(g, tip, mx, my);
		ScreenAnim.end(g, pushed);
		g.pose().popMatrix();
		if (intro != null) {
			g.nextStratum();
			intro.draw(g, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
			if (intro.done()) intro = null;
		}
	}

	private String lastTip = null;
	private long tipSince = 0;

	/** A small rounded card under the cursor that fades in once you rest on something. */
	private void drawTooltip(GuiGraphicsExtractor g, @Nullable String tip, int mx, int my) {
		if (tip == null || tip.isEmpty()) { lastTip = null; return; }
		long now = System.currentTimeMillis();
		if (!tip.equals(lastTip)) { lastTip = tip; tipSince = now; }
		float f = tip.equals(tooltipFlash) ? 1 : Math.min(1, (now - tipSince - 280) / 140f);
		if (f <= 0) return;
		List<String> lines = new ArrayList<>();
		StringBuilder cur = new StringBuilder();
		int w = 0;
		for (String word : tip.split(" ")) {
			if (cur.length() > 0 && Txt.mw(cur + " " + word) > 180) { lines.add(cur.toString()); cur.setLength(0); }
			if (cur.length() > 0) cur.append(' ');
			cur.append(word);
		}
		lines.add(cur.toString());
		for (String l : lines) w = Math.max(w, Txt.mw(l));
		int bw = w + 14, bh = lines.size() * 10 + 8;
		int x = Math.max(4, Math.min(width - bw - 4, mx + 9)), y = my + 14;
		if (y + bh > height - 4) y = my - bh - 6;
		g.nextStratum();
		float old = Theme.alpha;
		Theme.alpha = old * f;
		Ui.glow(g, x + 2, y + 3, bw - 4, bh - 4, 14, Theme.fade(0x90000000));
		Ui.round(g, x, y, bw, bh, 6, Theme.fade(0xF61A1628));
		Ui.ring(g, x, y, bw, bh, 6, Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 130)));
		for (int i = 0; i < lines.size(); i++) Txt.menu(g, lines.get(i), x + 7, y + 5 + i * 10, Theme.fade(0xFFE9E5F5), false);
		Theme.alpha = old;
	}

	private void drawTopBar(GuiGraphicsExtractor g, int mx, int my) {
		dev.cry.client.hub.Notifications.drawTear(g, 10, 8, Theme.accent());
		String title = CryClient.NAME;
		Txt.menu(g, title, 22, 10, Theme.fade(0xFFFFFFFF), false);
		Txt.menu(g, CryClient.VERSION, 22 + Txt.mw(title) + 5, 10, Theme.textDim(), false);

		int w = 176, h = 18, x0 = (width - w) / 2, y0 = 6, x1 = x0 + w, y1 = y0 + h;
		float f = Ui.hover("search", searchFocused), hv = Ui.hover("searchHover", in(mx, my, x0, y0, x1, y1));
		Ui.glow(g, x0 + 4, y0 + 4, w - 8, h - 8, 14, ColorUtil.withAlpha(Theme.accentRaw(), Math.round(90 * f * Theme.alpha)));
		Ui.round(g, x0, y0, w, h, 9, Theme.panel());
		Ui.ring(g, x0, y0, w, h, 9, Ui.mix(Theme.fade(Ui.mix(0x24FFFFFF, 0x50FFFFFF, hv)), Theme.accent(), f));
		// magnifier
		Ui.ring(g, x0 + 7, y0 + 5, 7, 7, 3, Theme.textDim());
		g.pose().pushMatrix();
		g.pose().translate(x0 + 13f, y0 + 11f);
		g.pose().rotate((float) Math.PI / 4);
		Ui.rect(g, 0, -0.4f, 3.2f, 0.9f, Theme.textDim());
		g.pose().popMatrix();
		boolean empty = search.isEmpty();
		String shown = empty && !searchFocused ? "Search modules" : search + (searchFocused && blink() ? "|" : "");
		Txt.menu(g, Txt.fitMenu(shown, w - 38), x0 + 19, y0 + 5, empty && !searchFocused ? Theme.textDim() : Theme.text(), false);
		regions.add(new Region(x0, y0, x1, y1, (b, x, y) -> { unfocus(); searchFocused = true; return true; }));
		if (!empty) {
			boolean hx = in(mx, my, x1 - 18, y0, x1, y1);
			cross(g, x1 - 13, y0 + 6, hx ? Theme.text() : Theme.textDim());
			regions.add(new Region(x1 - 18, y0, x1, y1, (b, x, y) -> { search = ""; return true; }));
		}
	}

	/** A 6x6 close icon drawn with two thin diagonals. */
	private static void cross(GuiGraphicsExtractor g, int x, int y, int col) {
		for (int s = -1; s <= 1; s += 2) {
			g.pose().pushMatrix();
			g.pose().translate(x + 3f, y + 3f);
			g.pose().rotate(s * (float) Math.PI / 4);
			Ui.rect(g, -3.8f, -0.45f, 7.6f, 0.9f, col);
			g.pose().popMatrix();
		}
	}

	/** A small arrow; turn is 0 for pointing right and 1 for pointing down. */
	private static void chevron(GuiGraphicsExtractor g, float cx, float cy, float turn, float size, int col) {
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(turn * (float) Math.PI / 2);
		for (int s = -1; s <= 1; s += 2) {
			g.pose().pushMatrix();
			g.pose().translate(size / 2, 0);
			g.pose().rotate(s * (float) Math.PI * 0.75f);
			Ui.rect(g, -0.3f, -0.45f, size * 1.35f, 0.9f, col);
			g.pose().popMatrix();
		}
		g.pose().popMatrix();
	}

	private void drawBottomBar(GuiGraphicsExtractor g, int mx, int my) {
		int h = 16, y0 = height - h - 6, x = 10;
		g.fillGradient(0, height - 40, width, height, 0x00000000, Theme.fade(0xD0060509));
		regions.add(new Region(0, y0 - 3, width, height, (b, px, py) -> true));
		if (renamingProfile) {
			int w = Math.max(100, Txt.mw(profileText) + 18);
			Ui.round(g, x, y0, w, h, 5, Theme.widget());
			Ui.ring(g, x, y0, w, h, 5, Theme.accent());
			Txt.menu(g, profileText + (blink() ? "|" : ""), x + 7, y0 + 4, Theme.text(), false);
			regions.add(new Region(x, y0, x + w, y0 + h, (b, px, py) -> { renamingProfile = true; return true; }));
			x += w;
			x = button(g, x + 4, y0, "Save name", mx, my, "Or press Enter", (b, px, py) -> { finishProfileRename(); return true; });
		} else {
			x = button(g, x, y0, "Profile: " + ConfigManager.profile, mx, my, "Left click: next profile. Right click: previous.", (b, px, py) -> {
				List<String> ps = ConfigManager.profiles();
				int i;
				if (b == InputConstants.MOUSE_BUTTON_RIGHT) i = Math.floorMod(ps.indexOf(ConfigManager.profile) - 1, ps.size());
				else i = Math.floorMod(ps.indexOf(ConfigManager.profile) + 1, ps.size());
				ConfigManager.switchProfile(ps.get(i));
				return true;
			});
			x = button(g, x + 4, y0, "Rename", mx, my, "Give this profile a name", (b, px, py) -> {
				unfocus(); renamingProfile = true; profileText = ConfigManager.profile; return true;
			});
		}
		boolean anyMoved = false;
		for (Panel p : panels) anyMoved |= p.moved;
		if (anyMoved) x = button(g, x + 4, y0, "Tidy up", mx, my, "Put every panel back in its place", (b, px, py) -> {
			for (Panel p : panels) p.moved = false;
			savePanels();
			init();
			return true;
		});
		x = button(g, x + 4, y0, "New", mx, my, "Copy your current setup into a new profile, then name it", (b, px, py) -> {
			List<String> ps = ConfigManager.profiles();
			int n = 1;
			while (ps.contains("profile " + n)) n++;
			ConfigManager.switchProfile("profile " + n);
			unfocus(); renamingProfile = true; profileText = "";
			return true;
		});
		x = button(g, x + 4, y0, "Delete", mx, my, "Delete the current profile (not 'default')", (b, px, py) -> {
			ConfigManager.deleteProfile(ConfigManager.profile);
			return true;
		});
		x = button(g, x + 4, y0, "Folder", mx, my, "Open the folder where your settings are saved (config/cryclient)", (b, px, py) -> {
			ConfigManager.save();
			com.mojang.blaze3d.Blaze3D.openPath(ConfigManager.folder());
			return true;
		});
		x = button(g, x + 4, y0, "HUD Editor", mx, my, "Move and resize your HUD", (b, px, py) -> {
			savePanels();
			ConfigManager.save();
			minecraft.gui.setScreen(new HudEditorScreen(this));
			return true;
		});
		String hint = "Left click toggles, right click opens settings";
		if (x + 16 + Txt.mw(hint) <= width) Txt.menu(g, hint, width - Txt.mw(hint) - 10, y0 + 4, Theme.textDim(), false);
	}

	private int button(GuiGraphicsExtractor g, int x, int y, String label, int mx, int my, String tip, Click c) {
		int w = Txt.mw(label) + 14, h = 16;
		boolean hover = in(mx, my, x, y, x + w, y + h);
		float k = Ui.hover("btn" + (label.startsWith("Profile: ") ? "Profile" : label), hover);
		Ui.round(g, x, y, w, h, 5, Ui.mix(Theme.panel(), Theme.accentDim(), k));
		Ui.ring(g, x, y, w, h, 5, Ui.mix(Theme.fade(0x24FFFFFF), Theme.accent(), k));
		Txt.menu(g, label, x + 7, y + 4, Ui.mix(Theme.text(), Theme.fade(0xFFFFFFFF), k), false);
		regions.add(new Region(x, y, x + w, y + h, c));
		if (hover) tooltip = tip;
		return x + w;
	}

	private void drawPanel(GuiGraphicsExtractor g, Panel p, int mx, int my) {
		List<Module> mods = new ArrayList<>();
		for (Module m : ModuleManager.byCategory(p.category)) if (matches(m)) mods.add(m);
		if (!search.isEmpty() && mods.isEmpty()) return;

		int x0 = p.x, y0 = p.y, x1 = x0 + PANEL_W;
		boolean collapsed = p.collapsed && search.isEmpty();
		int fullH = mods.size() * ROW_H + 6;
		int maxH = Math.max(ROW_H * 3, height - 30 - (y0 + HEADER_H));
		if (!p.moved && search.isEmpty()) maxH = Math.min(maxH, p.cap);
		float open = Ui.ease("open" + p.category.name(), collapsed ? 0 : 1, 14);
		int bodyH = Math.round(Math.min(fullH, maxH) * open);
		p.fullH = fullH; p.bodyH = bodyH;
		p.scroll = Math.max(0, Math.min(p.scroll, Math.max(0, fullH - Math.min(fullH, maxH))));

		Ui.card(g, x0, y0, PANEL_W, HEADER_H + bodyH, 7, Theme.panel());
		// header: a touch lighter at the top, with an accent line that fades out
		if (bodyH > 6) Ui.roundTop(g, x0, y0, PANEL_W, HEADER_H, 7, Theme.fade(ColorUtil.withAlpha(ModuleManager.THEME.header.color(), 150)));
		int on0 = 0;
		for (Module m : mods) if (m.isEnabled() && m.toggleable) on0++;
		Txt.menu(g, p.category.title, x0 + 9, y0 + 6, Theme.fade(0xFFFFFFFF), false);
		if (on0 > 0) {
			String n = String.valueOf(on0);
			int nw = Txt.mw(n) + 8;
			Ui.round(g, x1 - 18 - nw, y0 + 4, nw, 11, 5, Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 60)));
			Txt.menu(g, n, x1 - 14 - nw, y0 + 5, Theme.enabledText(), false);
		}
		chevron(g, x1 - 10, y0 + HEADER_H / 2f, open, 4, Theme.textDim());
		if (open > 0.02f) {
			int seg = PANEL_W / 12;
			for (int i = 0; i < 12; i++) {
				int a = Math.round(230 * (1 - i / 12f) * open * Theme.alpha);
				Ui.rect(g, x0 + i * PANEL_W / 12f, y0 + HEADER_H - 0.5f, PANEL_W / 12f, 0.75f, ColorUtil.withAlpha(Theme.accentRaw(), a));
			}
		}
		regions.add(new Region(x0, y0, x1, y0 + HEADER_H, (b, x, y) -> {
			if (b == InputConstants.MOUSE_BUTTON_RIGHT || x >= x1 - 18) { p.collapsed = !p.collapsed; return true; }
			draggingPanel = p;
			dragOffX = x - p.x; dragOffY = y - p.y;
			panels.remove(p); panels.add(p); // bring to front
			return true;
		}));
		if (bodyH < 4) return;

		int clipTop = y0 + HEADER_H, clipBottom = y0 + HEADER_H + bodyH - 1;
		g.enableScissor(x0, clipTop, x1, clipBottom);
		float sc = Ui.ease("scroll" + p.category.name(), p.scroll, 22);
		int y = Math.round(y0 + HEADER_H + 3 - sc);
		if (my < clipTop || my >= clipBottom) mx = -1000;
		for (Module m : mods) {
			int ry = y;
			y += ROW_H;
			if (ry + ROW_H <= clipTop || ry >= clipBottom) continue;
			boolean hover = in(mx, my, x0, ry, x1, ry + ROW_H);
			float on = Ui.ease("on" + m.name, m.isEnabled() ? 1 : 0, 12), hv = Ui.hover("row" + m.name, hover);
			int rx = x0 + 3, rw = PANEL_W - 6, rh = ROW_H - 1;
			if (on > 0.01f) Ui.round(g, rx, ry, rw, rh, 4, Ui.mix(Theme.enabledRow() & 0xFFFFFF, Theme.enabledRow(), on));
			if (hv > 0.01f) Ui.round(g, rx, ry, rw, rh, 4, Theme.fade(ColorUtil.withAlpha(0xFFFFFF, Math.round(26 * hv))));
			if (openModule == m) Ui.ring(g, rx, ry, rw, rh, 4, Theme.accent());
			if (on > 0.01f) {
				int bh = Math.round(8 * on);
				Ui.round(g, rx + 2, ry + (rh - bh) / 2, 2, bh, 1, Theme.accent());
			}
			boolean more = !m.settings.isEmpty() || m.toggleable;
			String k = m.bind > 0 ? shortKey(m.bind) : "";
			int kw = k.isEmpty() ? 0 : Txt.mw(k) + 6;
			int nameX = x0 + 9 + Math.round(1.5f * hv + 2 * on);
			Txt.menu(g, Txt.fitMenuEnd(m.name, x1 - 8 - (more ? 10 : 0) - kw - nameX), nameX, ry + 4, Ui.mix(Theme.text(), Theme.enabledText(), on), false);
			if (more) for (int d = 0; d < 3; d++) Ui.rect(g, x1 - 13 + d * 2.6f, ry + rh / 2f - 0.5f, 1.2f, 1.2f, Ui.mix(Theme.textDim() & 0x70FFFFFF, Theme.text(), hv));
			if (kw > 0) {
				Ui.round(g, x1 - 17 - kw, ry + 2, kw, 10, 3, Theme.widget());
				Txt.menu(g, k, x1 - 14 - kw, ry + 3, Theme.textDim(), false);
			}
			if (hover) tooltip = m.description;
			addIfVisible(x0, ry, x1, ry + ROW_H, clipTop, clipBottom, (b, x, yy) -> {
				if (b == InputConstants.MOUSE_BUTTON_RIGHT || !m.toggleable || more && x >= x1 - 16) openWindow(m);
				else if (b == InputConstants.MOUSE_BUTTON_LEFT) m.toggle();
				else if (b == 2) { openWindow(m); listeningModuleBind = true; }
				return true;
			});
		}
		g.disableScissor();
		if (p.fullH > p.bodyH && open > 0.98f) {
			int barH = Math.max(10, bodyH * bodyH / p.fullH);
			float barY = clipTop + 2 + (bodyH - 6 - barH) * sc / Math.max(1, p.fullH - bodyH);
			Ui.rect(g, x1 - 2.5f, barY, 1.2f, barH, Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 190)));
		}
	}

	public void openWindow(Module m) {
		if (openModule != m) { winScroll = 0; expandedColor = null; winOpenedAt = System.currentTimeMillis(); }
		openModule = m;
		unfocus();
	}

	private void drawWindow(GuiGraphicsExtractor g, Module m, int mx, int my) {
		int x0 = winX, y0 = winY, x1 = x0 + WIN_W;
		int maxH = height - y0 - 32;

		// measure content
		List<String> desc = wrap(m.description, WIN_W - 20);
		int contentH = desc.size() * 10 + 10 + (m.toggleable ? WIN_ROW : 0) + WIN_ROW + 8;
		for (Setting<?> s : m.settings) if (s.isVisible()) contentH += settingHeight(s);
		winContentH = contentH;
		int head = 22;
		int target = Math.min(contentH, Math.max(40, maxH - head));
		int bodyH = Math.round(Ui.ease("winH", target, 18));
		winScroll = Math.max(0, Math.min(winScroll, contentH - target));

		g.nextStratum();
		float was = Theme.alpha, in = ModuleManager.CLICK_GUI.animations.get() ? Math.min(1, (System.currentTimeMillis() - winOpenedAt) / 160f) : 1;
		float e = 1 - (1 - in) * (1 - in);
		Theme.alpha = was * Math.max(0.05f, e);
		g.pose().pushMatrix();
		g.pose().translate((1 - e) * 10, 0);

		Ui.glow(g, x0 + 2, y0 + 4, WIN_W - 4, head + bodyH - 2, 22, Theme.fade(0x90000000));
		Ui.round(g, x0, y0, WIN_W, head + bodyH, 8, Theme.panelOpaque());
		Ui.roundTop(g, x0, y0, WIN_W, head, 8, Theme.header());
		Ui.ring(g, x0, y0, WIN_W, head + bodyH, 8, Theme.fade(0x38FFFFFF));
		float lit = Ui.ease("on" + m.name, m.isEnabled() ? 1 : 0, 12);
		if (m.toggleable) Ui.round(g, x0 + 9, y0 + 9, 4, 4, 2, Ui.mix(Theme.textDim(), Theme.accent(), lit));
		Txt.menu(g, m.name, x0 + (m.toggleable ? 18 : 10), y0 + 7, Theme.fade(0xFFFFFFFF), false);
		boolean hx = in(mx, my, x1 - 20, y0, x1, y0 + head);
		float hk = Ui.hover("winClose", hx);
		Ui.round(g, x1 - 18, y0 + 4, 14, 14, 4, ColorUtil.withAlpha(0xFF5A5A, Math.round(110 * hk * Theme.alpha)));
		cross(g, x1 - 14, y0 + 8, Ui.mix(Theme.textDim(), Theme.fade(0xFFFFFFFF), hk));
		regions.add(new Region(x0, y0, x1, y0 + head, (b, x, y) -> {
			if (x >= x1 - 20) { openModule = null; unfocus(); return true; }
			draggingWindow = true;
			dragOffX = x - winX; dragOffY = y - winY;
			return true;
		}));
		// block clicks from falling through the window body
		int by0 = y0 + head, by1 = by0 + bodyH;
		winRect = new int[] { x0, y0, x1, by1 };
		List<Region> before = new ArrayList<>(regions);
		regions.clear();
		regions.add(new Region(x0, by0, x1, by1, (b, x, y) -> true));

		g.enableScissor(x0, by0, x1, by1 - 1);
		float sc = Ui.ease("winScroll" + m.name, winScroll, 22);
		int y = Math.round(by0 + 6 - sc);
		for (String l : desc) { Txt.menu(g, l, x0 + 10, y, Theme.textDim(), false); y += 10; }
		y += 4;
		if (m.toggleable) {
			y = drawToggle(g, x0, y, "Enabled", m.isEnabled(), mx, my, by0, by1, () -> m.toggle(), null);
		}
		// module keybind
		{
			int ry = y;
			String val = listeningModuleBind ? "Press a key" : (m.bind > 0 ? keyName(m.bind) : "None");
			boolean hov = in(mx, my, x0, ry, x1, ry + WIN_ROW) && my >= by0 && my < by1;
			rowHover(g, "bind", x0, ry, WIN_ROW, hov);
			Txt.menu(g, "Keybind", x0 + 10, ry + 5, Theme.text(), false);
			drawPill(g, x1 - 10 - Txt.mw(val) - 10, ry + 3, val, listeningModuleBind);
			if (hov) tooltip = "Click, then press a key to toggle this module. Backspace clears it.";
			addIfVisible(x0, ry, x1, ry + WIN_ROW, by0, by1, (b, xx, yy) -> {
				unfocus();
				if (b == InputConstants.MOUSE_BUTTON_RIGHT) m.bind = 0; else listeningModuleBind = true;
				return true;
			});
			y += WIN_ROW;
		}
		for (Setting<?> s : m.settings) {
			if (!s.isVisible()) continue;
			y = drawSetting(g, s, x0, x1, y, mx, my, by0, by1);
		}
		g.disableScissor();

		// scrollbar
		if (contentH > bodyH) {
			int barH = Math.max(12, bodyH * bodyH / contentH);
			float barY = by0 + 2 + (bodyH - 8 - barH) * sc / Math.max(1, contentH - bodyH);
			Ui.rect(g, x1 - 3f, barY, 1.4f, barH, Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 200)));
		}
		g.pose().popMatrix();
		Theme.alpha = was;

		// window regions are on top: put them after panel regions
		List<Region> win = new ArrayList<>(regions);
		regions.clear();
		regions.addAll(before);
		regions.addAll(win);
	}

	private void rowHover(GuiGraphicsExtractor g, String key, int x0, int y, int h, boolean hov) {
		float k = Ui.hover("set" + key, hov);
		if (k > 0.01f) Ui.round(g, x0 + 4, y, WIN_W - 8, h, 4, Theme.fade(ColorUtil.withAlpha(0xFFFFFF, Math.round(18 * k))));
	}

	private int settingHeight(Setting<?> s) {
		if (s instanceof NumberSetting) return 27;
		if (s instanceof ColorSetting c) return c == expandedColor ? WIN_ROW + 4 * 13 + WIN_ROW + 6 : WIN_ROW;
		if (s instanceof TextSetting) return 34;
		if (s instanceof ActionSetting) return 22;
		return WIN_ROW;
	}

	private int drawSetting(GuiGraphicsExtractor g, Setting<?> s, int x0, int x1, int y, int mx, int my, int by0, int by1) {
		int sh = settingHeight(s);
		boolean hov = in(mx, my, x0, y, x1, y + sh) && my >= by0 && my < by1;
		if (hov) tooltip = s.description;
		if (y + sh < by0 || y > by1) return y + sh; // scrolled out of view

		if (s instanceof BoolSetting b) {
			return drawToggle(g, x0, y, b.name, b.get(), mx, my, by0, by1, b::toggle, s.description);
		}
		if (s instanceof NumberSetting n) {
			int sx0 = x0 + 12, sx1 = x1 - 12;
			boolean drag = activeSlider != null && activeSlider.owner() == n;
			rowHover(g, s.name, x0, y, sh, hov);
			Txt.menu(g, n.name, x0 + 10, y + 4, Theme.text(), false);
			String v = n.display();
			Txt.menu(g, v, x1 - 10 - Txt.mw(v), y + 4, Theme.enabledText(), false);
			double f = (n.get() - n.min) / (n.max - n.min);
			Ui.slider(g, sx0, sx1, y + 17, Ui.ease("num" + openModule.name + n.name, (float) f, 28), Ui.hover("knob" + s.name, hov || drag));
			addIfVisible(x0, y, x1, y + sh, by0, by1, (b, xx, yy) -> {
				if (b == InputConstants.MOUSE_BUTTON_RIGHT) { n.reset(); return true; }
				activeSlider = new SliderDrag(sx0, sx1, frac -> n.set(n.min + frac * (n.max - n.min)), n);
				activeSlider.apply(xx);
				return true;
			});
			return y + sh;
		}
		if (s instanceof ModeSetting m) {
			rowHover(g, s.name, x0, y, sh, hov);
			Txt.menu(g, m.name, x0 + 10, y + 5, Theme.text(), false);
			int vw = Txt.mw(m.get()) + 26, vx = x1 - 10 - vw;
			Ui.round(g, vx, y + 2, vw, 14, 5, Theme.widget());
			chevron(g, vx + 6, y + 9, 2, 3, Theme.textDim());
			chevron(g, x1 - 16, y + 9, 0, 3, Theme.textDim());
			Txt.menu(g, m.get(), vx + 13, y + 5, Theme.enabledText(), false);
			addIfVisible(x0, y, x1, y + sh, by0, by1, (b, xx, yy) -> { m.cycle(b == InputConstants.MOUSE_BUTTON_RIGHT || xx >= vx && xx < vx + 12 ? -1 : 1); return true; });
			return y + sh;
		}
		if (s instanceof ColorSetting c) {
			if (c != expandedColor) rowHover(g, s.name, x0, y, WIN_ROW, hov);
			else Ui.round(g, x0 + 4, y, WIN_W - 8, sh - 2, 5, Theme.fade(0x12FFFFFF));
			Txt.menu(g, c.name, x0 + 10, y + 5, Theme.text(), false);
			int sw = x1 - 36;
			Ui.glow(g, sw + 3, y + 6, 20, 6, 8, Theme.fade(ColorUtil.withAlpha(c.color(), 90)));
			Ui.round(g, sw, y + 4, 26, 10, 5, Theme.fade(c.color() | 0xFF000000));
			Ui.ring(g, sw, y + 4, 26, 10, 5, Theme.fade(0x50FFFFFF));
			addIfVisible(x0, y, x1, y + WIN_ROW, by0, by1, (b, xx, yy) -> { expandedColor = expandedColor == c ? null : c; return true; });
			int yy = y + WIN_ROW;
			if (c == expandedColor) {
				float[] hsb = c.hsb();
				int alpha = c.alpha();
				int pure = 0xFF000000 | ColorUtil.hsbToRgb(hsb[0], 1f, 1f);
				yy = colorSlider(g, x0, x1, yy, "Hue", hsb[0], 0, 0, true, by0, by1, f -> { float[] h = c.hsb(); c.setHsb(f, h[1], h[2], c.alpha()); });
				yy = colorSlider(g, x0, x1, yy, "Color", hsb[1], 0xFFFFFFFF, pure, false, by0, by1, f -> { float[] h = c.hsb(); c.setHsb(h[0], f, h[2], c.alpha()); });
				yy = colorSlider(g, x0, x1, yy, "Light", hsb[2], 0xFF000000, 0xFF000000 | ColorUtil.hsbToRgb(hsb[0], hsb[1], 1f), false, by0, by1, f -> { float[] h = c.hsb(); c.setHsb(h[0], h[1], f, c.alpha()); });
				yy = colorSlider(g, x0, x1, yy, "Alpha", alpha / 255f, 0xFF26262E, c.color() | 0xFF000000, false, by0, by1, f -> { float[] h = c.hsb(); c.setHsb(h[0], h[1], h[2], Math.round(f * 255)); });
				drawToggle(g, x0, yy + 1, "Rainbow", c.rainbow, mx, my, by0, by1, () -> c.rainbow = !c.rainbow, "Cycle through colors");
			}
			return y + sh;
		}
		if (s instanceof TextSetting t) {
			Txt.menu(g, t.name, x0 + 10, y + 3, Theme.text(), false);
			int bx0 = x0 + 10, bx1 = x1 - 10, by = y + 14;
			float k = Ui.hover("txt" + s.name, focusedText == t);
			Ui.glow(g, bx0 + 3, by + 3, bx1 - bx0 - 6, 10, 10, ColorUtil.withAlpha(Theme.accentRaw(), Math.round(80 * k * Theme.alpha)));
			Ui.round(g, bx0, by, bx1 - bx0, 16, 5, Theme.widget());
			Ui.ring(g, bx0, by, bx1 - bx0, 16, 5, Ui.mix(Theme.fade(0x24FFFFFF), Theme.accent(), k));
			boolean ph = t.get().isEmpty() && focusedText != t;
			String v = ph ? "Click to type" : t.get() + (focusedText == t && blink() ? "|" : "");
			Txt.menu(g, Txt.fitMenu(v, bx1 - bx0 - 12), bx0 + 6, by + 4, ph ? Theme.textDim() : Theme.text(), false);
			addIfVisible(bx0, by, bx1, by + 16, by0, by1, (b, xx, yy) -> { unfocus(); focusedText = t; return true; });
			return y + sh;
		}
		if (s instanceof KeySetting k) {
			rowHover(g, s.name, x0, y, sh, hov);
			Txt.menu(g, k.name, x0 + 10, y + 5, Theme.text(), false);
			String v = listeningKey == k ? "Press a key" : k.keyName();
			drawPill(g, x1 - 10 - Txt.mw(v) - 10, y + 3, v, listeningKey == k);
			addIfVisible(x0, y, x1, y + sh, by0, by1, (b, xx, yy) -> { unfocus(); listeningKey = k; return true; });
			return y + sh;
		}
		if (s instanceof ActionSetting a) {
			int bx0 = x0 + 10, bx1 = x1 - 10;
			float h = Ui.hover("act" + s.name, in(mx, my, bx0, y + 3, bx1, y + 19) && my >= by0 && my < by1);
			Ui.round(g, bx0, y + 3, bx1 - bx0, 16, 5, Ui.mix(Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 70)), Theme.accent(), h));
			Ui.ring(g, bx0, y + 3, bx1 - bx0, 16, 5, Theme.fade(ColorUtil.withAlpha(Theme.accentRaw(), 160)));
			Txt.menu(g, a.name, (bx0 + bx1 - Txt.mw(a.name)) / 2, y + 7, Theme.fade(0xFFFFFFFF), false);
			addIfVisible(bx0, y + 3, bx1, y + 19, by0, by1, (b, xx, yy) -> { a.run(); return true; });
			return y + sh;
		}
		return y;
	}

	private int colorSlider(GuiGraphicsExtractor g, int x0, int x1, int y, String label, float value, int from, int to, boolean hue, int by0, int by1, java.util.function.Consumer<Float> set) {
		int sx0 = x0 + 42, sx1 = x1 - 14, w = sx1 - sx0;
		Txt.menu(g, label, x0 + 12, y + 2, Theme.textDim(), false);
		int c0 = hue ? 0xFFFF0000 : from, c1 = hue ? 0xFFFF0000 : to;
		Ui.round(g, sx0 - 3, y + 3, 8, 6, 3, Theme.fade(c0));
		Ui.round(g, sx1 - 5, y + 3, 8, 6, 3, Theme.fade(c1));
		int n = hue ? 48 : 24;
		for (int i = 0; i < n; i++) {
			int col = hue ? 0xFF000000 | ColorUtil.hsbToRgb((i + 0.5f) / n, 1f, 1f) : Ui.mix(from, to, (i + 0.5f) / n);
			int a = sx0 + i * w / n, b = sx0 + (i + 1) * w / n;
			g.fill(a, y + 3, b, y + 9, Theme.fade(col));
		}
		g.pose().pushMatrix();
		g.pose().translate(sx0 + w * value, y + 6);
		Ui.glow(g, -3, -3, 6, 6, 8, Theme.fade(0x80000000));
		Ui.round(g, -4, -4, 8, 8, 4, Theme.fade(0xFFFFFFFF));
		g.pose().popMatrix();
		addIfVisible(sx0 - 5, y, sx1 + 5, y + 13, by0, by1, (b, xx, yy) -> {
			activeSlider = new SliderDrag(sx0, sx1, f -> set.accept((float) (double) f), null);
			activeSlider.apply(xx);
			return true;
		});
		return y + 13;
	}

	private int drawToggle(GuiGraphicsExtractor g, int x0, int y, String name, boolean on, int mx, int my, int by0, int by1, Runnable toggle, @Nullable String tip) {
		int x1 = x0 + WIN_W;
		boolean hov = in(mx, my, x0, y, x1, y + WIN_ROW) && my >= by0 && my < by1;
		rowHover(g, name, x0, y, WIN_ROW, hov);
		Txt.menu(g, name, x0 + 10, y + 5, Theme.text(), false);
		Ui.toggle(g, x1 - 30, y + 4, Ui.ease("sw" + (openModule == null ? "" : openModule.name) + name, on ? 1 : 0, 16));
		addIfVisible(x0, y, x1, y + WIN_ROW, by0, by1, (b, xx, yy) -> { toggle.run(); return true; });
		return y + WIN_ROW;
	}

	private void drawPill(GuiGraphicsExtractor g, int x, int y, String text, boolean active) {
		int w = Txt.mw(text) + 10;
		Ui.round(g, x, y, w, 12, 4, active ? Theme.accent() : Theme.widget());
		Ui.ring(g, x, y, w, 12, 4, Theme.fade(0x24FFFFFF));
		Txt.menu(g, text, x + 5, y + 2, active ? Theme.fade(0xFFFFFFFF) : Theme.text(), false);
	}

	private void addIfVisible(int x0, int y0, int x1, int y1, int clipY0, int clipY1, Click c) {
		int a = Math.max(y0, clipY0), b = Math.min(y1, clipY1);
		if (b > a) regions.add(new Region(x0, a, x1, b, c));
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		e = new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo());
		if (intro != null && !intro.revealing()) { intro.skip(); return true; }
		int mx = (int) e.x(), my = (int) e.y(), b = e.button();
		if (listeningModuleBind || listeningKey != null) {
			// clicking anywhere cancels key listening
			listeningModuleBind = false; listeningKey = null;
			return true;
		}
		// clicking somewhere else drops text focus; handlers re-focus if they're a text box
		searchFocused = false;
		focusedText = null;
		boolean wasRenaming = renamingProfile;
		renamingProfile = false;
		boolean handled = false;
		for (int i = regions.size() - 1; i >= 0; i--) {
			Region r = regions.get(i);
			if (in(mx, my, r.x0, r.y0, r.x1, r.y1) && r.click.onClick(b, mx, my)) { handled = true; break; }
		}
		if (wasRenaming && !renamingProfile) { renamingProfile = true; finishProfileRename(); }
		if (handled) return true;
		unfocus();
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		e = new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo());
		draggingPanel = null;
		draggingWindow = false;
		activeSlider = null;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		e = new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo());
		int mx = (int) e.x(), my = (int) e.y();
		if (draggingPanel != null) {
			draggingPanel.moved = true;
			draggingPanel.x = Math.max(0, Math.min(width - PANEL_W, mx - dragOffX));
			draggingPanel.y = Math.max(0, Math.min(height - HEADER_H, my - dragOffY));
			return true;
		}
		if (draggingWindow) {
			winX = Math.max(0, Math.min(width - WIN_W, mx - dragOffX));
			winY = Math.max(0, Math.min(height - HEADER_H - 30, my - dragOffY));
			return true;
		}
		if (activeSlider != null) { activeSlider.apply(mx); return true; }
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		x /= k; y /= k;
		if (openModule != null && in((int) x, (int) y, winX, winY, winX + WIN_W, height)) {
			winScroll -= (int) (sy * 14);
			winScroll = Math.max(0, winScroll);
			return true;
		}
		// scroll inside a panel that's too tall, anything else does nothing
		for (int i = panels.size() - 1; i >= 0; i--) {
			Panel p = panels.get(i);
			if (p.fullH > p.bodyH && in((int) x, (int) y, p.x, p.y + HEADER_H, p.x + PANEL_W, p.y + HEADER_H + p.bodyH)) {
				p.scroll -= (int) (sy * ROW_H);
				return true;
			}
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (intro != null && !intro.revealing()) { intro.skip(); return true; }
		int key = e.key();
		if (listeningModuleBind && openModule != null) {
			openModule.bind = (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) ? 0 : key;
			listeningModuleBind = false;
			return true;
		}
		if (listeningKey != null) {
			listeningKey.set((key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_BACKSPACE) ? 0 : key);
			listeningKey = null;
			return true;
		}
		if (renamingProfile) {
			if (key == InputConstants.KEY_BACKSPACE) { if (!profileText.isEmpty()) profileText = profileText.substring(0, profileText.length() - 1); return true; }
			if (key == InputConstants.KEY_RETURN) { finishProfileRename(); return true; }
			if (key == InputConstants.KEY_ESCAPE) { renamingProfile = false; return true; }
			return true;
		}
		if (focusedText != null) {
			if (key == InputConstants.KEY_BACKSPACE) {
				String v = focusedText.get();
				if (!v.isEmpty()) focusedText.set(v.substring(0, v.length() - 1));
				return true;
			}
			if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_ESCAPE) { focusedText = null; return true; }
			return true;
		}
		if (searchFocused) {
			if (key == InputConstants.KEY_BACKSPACE) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); return true; }
			if (key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_RETURN) { searchFocused = false; if (key == InputConstants.KEY_ESCAPE) search = ""; return true; }
			return true;
		}
		if (CryClient.OPEN_GUI.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		String c = e.codepointAsString();
		if (renamingProfile) {
			if (profileText.length() < 24 && e.isAllowedChatCharacter() && (c.equals(" ") || !ConfigManager.safe(c).equals("default"))) profileText += c;
			return true;
		}
		if (focusedText != null) {
			if (focusedText.get().length() < focusedText.maxLength && e.isAllowedChatCharacter()) focusedText.set(focusedText.get() + c);
			return true;
		}
		if (searchFocused) {
			if (search.length() < 24 && e.isAllowedChatCharacter()) search += c;
			return true;
		}
		// start typing anywhere = search
		if (!listeningModuleBind && listeningKey == null && e.isAllowedChatCharacter() && !c.isBlank()) {
			searchFocused = true;
			search += c;
			return true;
		}
		return super.charTyped(e);
	}

	// ------------------------------------------------------------------ helpers

	private void finishProfileRename() {
		renamingProfile = false;
		if (!profileText.isBlank() && !ConfigManager.renameProfile(profileText)) {
			tooltipFlash = "A profile with that name already exists";
			tooltipFlashUntil = System.currentTimeMillis() + 2000;
		}
	}

	private String tooltipFlash = null;
	private long tooltipFlashUntil = 0;

	private void unfocus() {
		if (renamingProfile) finishProfileRename();
		searchFocused = false;
		focusedText = null;
		listeningKey = null;
		listeningModuleBind = false;
	}

	private boolean matches(Module m) {
		if (search.isEmpty()) return true;
		String q = search.toLowerCase(Locale.ROOT);
		return m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q);
	}

	private static boolean in(int mx, int my, int x0, int y0, int x1, int y1) {
		return mx >= x0 && mx < x1 && my >= y0 && my < y1;
	}

	private static boolean blink() { return (System.currentTimeMillis() / 500) % 2 == 0; }

	private static String keyName(int key) {
		return InputConstants.Type.KEYBOARD.getOrCreate(key).getDisplayName().getString();
	}

	private static String shortKey(int key) {
		String s = keyName(key);
		return s.length() > 6 ? s.substring(0, 6) : s;
	}

	private List<String> wrap(String text, int w) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			if (Txt.mw(line + (line.isEmpty() ? "" : " ") + word) > w && !line.isEmpty()) {
				out.add(line.toString());
				line = new StringBuilder();
			}
			if (!line.isEmpty()) line.append(' ');
			line.append(word);
		}
		if (!line.isEmpty()) out.add(line.toString());
		return out;
	}

	static final class Panel {
		final Category category;
		int x, y;
		boolean collapsed, moved;
		int scroll, bodyH, fullH, need, cap;
		Panel(Category c, int x, int y) { this.category = c; this.x = x; this.y = y; }
	}

	interface Click { boolean onClick(int button, int x, int y); }

	record Region(int x0, int y0, int x1, int y1, Click click) {}

	static final class SliderDrag {
		final int x0, x1;
		final java.util.function.Consumer<Double> set;
		final @Nullable Object owner;
		SliderDrag(int x0, int x1, java.util.function.Consumer<Double> set, @Nullable Object owner) { this.x0 = x0; this.x1 = x1; this.set = set; this.owner = owner; }
		@Nullable Object owner() { return owner; }
		void apply(int mx) { set.accept(Math.max(0, Math.min(1, (mx - x0) / (double) (x1 - x0)))); }
	}
}
