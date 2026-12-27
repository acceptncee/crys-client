package dev.cry.client.menu;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.CryClient;
import dev.cry.client.ModuleManager;
import dev.cry.client.gui.ClickGuiScreen;
import dev.cry.client.gui.Theme;
import dev.cry.client.module.client.MainMenu;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.FilePicker;
import dev.cry.client.util.Txt;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Cry Client's main menu. */
public class CryTitleScreen extends Screen {

	private static final Identifier BG_ID = Identifier.fromNamespaceAndPath("cryclient", "menu_background");
	private static @Nullable DynamicTexture bgTexture;
	private static String bgLoaded = "";
	private static int bgW, bgH;
	private static boolean tipDismissed = false;

	private final long openedAt = System.currentTimeMillis();
	private final List<Btn> buttons = new ArrayList<>();
	private final List<Hit> hits = new ArrayList<>();

	private record Hit(int x0, int y0, int x1, int y1, Runnable r) {}

	private static final class Btn {
		final String label; final Runnable action; float hover;
		Btn(String l, Runnable a) { label = l; action = a; }
	}

	public CryTitleScreen() { super(Component.literal(CryClient.NAME)); }

	private MainMenu mod() { return ModuleManager.get(MainMenu.class); }

	@Override
	protected void init() {
		buttons.clear();
		buttons.add(new Btn("Singleplayer", () -> minecraft.gui.setScreen(new SelectWorldScreen(this))));
		buttons.add(new Btn("Multiplayer", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this))));
		buttons.add(new Btn("Cry Client", () -> minecraft.gui.setScreen(new ClickGuiScreen(this))));
		buttons.add(new Btn("Quests & Shop", () -> minecraft.gui.setScreen(new dev.cry.client.hub.CryHubScreen(this))));
		if (FabricLoader.getInstance().isModLoaded("modmenu"))
			buttons.add(new Btn("Mods", () -> minecraft.gui.setScreen(dev.cry.client.util.ModMenuCompat.list(this))));
		buttons.add(new Btn("Options", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options))));
		buttons.add(new Btn("Quit", () -> minecraft.stop()));
	}

	@Override public boolean shouldCloseOnEsc() { return false; }
	@Override public boolean isPauseScreen() { return false; }

	// ---------------------------------------------------------------- background

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		MainMenu m = mod();
		String mode = m == null ? "Panorama" : m.background.get();
		blurred = m != null && m.blur.get();
		if (mode.equals("Hands")) {
			drawHands(g, mx, my, m);
			if (blurred) { g.nextStratum(); g.blurBeforeThisStratum(); }
			return;
		}
		if (mode.equals("Image") && loadImage(m.image.get())) {
			// cover-fit: crop the image so it fills the screen without stretching
			float sr = (float) width / height, ir = (float) bgW / bgH;
			int sw = bgW, sh = bgH, u = 0, v = 0;
			if (ir > sr) { sw = Math.round(bgH * sr); u = (bgW - sw) / 2; } else { sh = Math.round(bgW / sr); v = (bgH - sh) / 2; }
			g.blit(RenderPipelines.GUI_TEXTURED, BG_ID, 0, 0, u, v, width, height, sw, sh, bgW, bgH);
		} else if (mode.equals("Gradient")) {
			int acc = Theme.accentRaw();
			g.fillGradient(0, 0, width, height, 0xFF000000 | ColorUtil.mul(acc, 0.55f), 0xFF0A0A12);
		} else {
			extractPanorama(g, a);
		}
		if (blurred) { g.nextStratum(); g.blurBeforeThisStratum(); }
		// darken the middle column and the bottom so the text reads on any picture
		g.fillGradient(0, 0, width, height / 2, 0x90000000, 0x20000000);
		g.fillGradient(0, height / 2, width, height, 0x20000000, 0xD0000000);
	}

	/** True if this frame's background was already blurred. */
	public boolean blurred;
	private long sceneStart = 0;
	/** Set by the Cry menu while it is open on top: it draws its own hands. */
	public boolean backdropOnly = false;
	/** Tests set this to look at an exact moment. */
	public static float fixedTime = -1;
	private final dev.cry.client.gui.Scene3D scene = new dev.cry.client.gui.Scene3D();

	/** Two hands reaching for the teardrop, live in 3D. Moving the mouse moves the camera around them. */
	private void drawHands(GuiGraphicsExtractor g, int mx, int my, MainMenu m) {
		boolean anim = m.animated.get();
		float amt = anim ? m.motion.getFloat() / 100f : 0;
		// hold the opening until the loading screen is gone
		if (sceneStart == 0 && minecraft.gui.overlay() == null) {
			if (anim && scene.film == null) scene.film = dev.cry.client.gui.HandFilm.start();
			if (!anim || scene.film == null || scene.film.started()) sceneStart = System.nanoTime();
		}
		float t = !anim ? 100 : fixedTime >= 0 ? fixedTime : sceneStart == 0 ? 0 : (System.nanoTime() - sceneStart) / 1e9f;
		scene.time = anim ? t : 0;
		scene.bothOrbs = m.rightHand.is("Orbs");
		scene.hands = !backdropOnly;
		scene.lively = m.lively.getFloat() / 100f;
		scene.opening(t);
		// the mouse takes over the camera once the opening has finished
		float free = amt * dev.cry.client.gui.Scene3D.smooth((t - dev.cry.client.gui.Scene3D.OPEN) / 0.8f);
		scene.yaw += dev.cry.client.gui.Ui.ease("menuCamX", (mx / (float) width - 0.5f) * -8f, 4) * free;
		scene.pitch += dev.cry.client.gui.Ui.ease("menuCamY", (my / (float) height - 0.5f) * 6f, 4) * free;
		scene.light *= anim ? 0.90f + 0.10f * (float) Math.sin(t * 1.6f) : 1;
		// every few seconds a soft ripple of light runs down the arm to the fingertip
		float c = (t - 3.5f) % 7f;
		scene.wave = anim && t > 3.5f && c < 2.2f ? 2.9f - c * 1.45f : -1;
		scene.waveStrength = 0.5f;
		scene.alpha = Math.min(1, t / 0.4f);
		scene.shiftY = -0.075f;
		g.fill(0, 0, width, height, 0xFF050409);
		scene.draw(g, width, height);
		g.fillGradient(0, height * 58 / 100, width, height, 0x00050409, 0xE8050409);
	}

	private static boolean loadImage(String name) {
		if (name == null || name.isEmpty()) return false;
		if (name.equals(bgLoaded)) return bgTexture != null;
		bgLoaded = name;
		Path p = MainMenu.dir().resolve(name);
		try (InputStream in = Files.newInputStream(p)) {
			NativeImage img = NativeImage.read(in);
			bgW = img.getWidth(); bgH = img.getHeight();
			DynamicTexture t = new DynamicTexture(() -> "cryclient menu background", img);
			net.minecraft.client.Minecraft.getInstance().getTextureManager().register(BG_ID, t);
			bgTexture = t;
			return true;
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't load menu background {}", p, e);
			bgTexture = null;
			return false;
		}
	}

	// ---------------------------------------------------------------- foreground

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		FilePicker.poll();
		hits.clear();
		MainMenu m = mod();
		boolean anim = m == null || m.animated.get();
		float t = anim ? Math.min(1f, (System.currentTimeMillis() - openedAt) / 450f) : 1f;
		float ease = 1f - (float) Math.pow(1f - t, 3);

		int cx = width / 2;
		// ---- logo: big, centered, with a soft light behind it
		float ls = Math.max(2f, Math.min(4f, height / 80f));
		String l1 = "Cry", l2 = "Client";
		int lw = Txt.mw(l1) + 3 + Txt.mw(l2);
		float logoY = height * 0.075f - (1f - ease) * 10;
		int la = Math.max(5, Math.round(255 * ease));
		dev.cry.client.gui.Ui.orb(g, cx, logoY + 4 * ls, lw * ls * 0.62f, (Math.round(70 * ease) << 24) | (Theme.accentRaw() & 0xFFFFFF));
		g.pose().pushMatrix();
		g.pose().translate(cx - lw * ls / 2f, logoY);
		g.pose().scale(ls, ls);
		Txt.menu(g, l1, 0, 0, ColorUtil.withAlpha(ColorUtil.withAlpha(0xCFC2FF, 255), la), false);
		Txt.menu(g, l2, Txt.mw(l1) + 3, 0, ColorUtil.withAlpha(0xFFFFFF, la), false);
		g.pose().popMatrix();
		String ver = CryClient.VERSION + " for Minecraft " + SharedConstants.getCurrentVersion().name();
		Txt.menu(g, ver, cx - Txt.mw(ver) / 2, Math.round(logoY + 11 * ls), ColorUtil.withAlpha(0xB9B4CC, Math.max(5, Math.round(200 * ease))), false);

		// ---- buttons: two big ones, then the rest in a row
		int bh = 22, bh2 = 18, gap = 6;
		int bottom = height - 24, row2 = bottom - bh2, row1 = row2 - gap - bh;
		int big = Math.min(150, (width - 40 - gap) / 2);
		menuButton(g, buttons.get(0), 0, cx - big - gap / 2, row1, big, bh, mx, my, anim, true);
		menuButton(g, buttons.get(1), 1, cx + gap / 2, row1, big, bh, mx, my, anim, true);
		int n = buttons.size() - 2, tw2 = 0;
		int[] ws = new int[n];
		for (int i = 0; i < n; i++) { ws[i] = Txt.mw(buttons.get(i + 2).label) + 20; tw2 += ws[i] + (i > 0 ? gap : 0); }
		int bx2 = cx - tw2 / 2;
		for (int i = 0; i < n; i++) {
			menuButton(g, buttons.get(i + 2), i + 2, bx2, row2, ws[i], bh2, mx, my, anim, false);
			bx2 += ws[i] + gap;
		}

		// ---- footer
		int by = height - 13, lx = 8;
		int tw = menuToggle(g, lx, by, mx, my, false);
		hits.add(new Hit(lx, by - 2, lx + tw, by + 10, () -> setVanilla(true)));
		lx += tw + 12;
		link(g, "Settings folder", lx, by, mx, my, () -> Blaze3D.openPath(dev.cry.client.config.ConfigManager.folder()));
		String copy = "Copyright Mojang AB. Do not distribute!";
		Txt.menu(g, copy, width - Txt.mw(copy) - 8, by, 0x80FFFFFF, false);
		String acc = minecraft.getUser().getName();
		int aw = Txt.mw(acc) + 22;
		dev.cry.client.gui.Ui.round(g, width - aw - 8, 8, aw, 16, 8, 0x70100D1A);
		dev.cry.client.gui.Ui.ring(g, width - aw - 8, 8, aw, 16, 8, 0x28FFFFFF);
		dev.cry.client.gui.Ui.round(g, width - aw - 1, 14, 4, 4, 2, 0xFF6BE58A);
		Txt.menu(g, acc, width - aw + 8, 12, 0xE0FFFFFF, false);

		// FPS tip
		if (m != null && m.fpsTip.get() && !tipDismissed && !FabricLoader.getInstance().isModLoaded("sodium")) drawTip(g, mx, my);
	}

	private void menuButton(GuiGraphicsExtractor g, Btn b, int i, int x, int y, int w, int h, int mx, int my, boolean anim, boolean big) {
		float bt = anim ? Math.max(0f, Math.min(1f, (System.currentTimeMillis() - openedAt - 250 - i * 55L) / 420f)) : 1f;
		float be = 1f - (float) Math.pow(1f - bt, 3);
		if (be <= 0.01f) return;
		boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
		float k = dev.cry.client.gui.Ui.hover("menu" + b.label, hov);
		int acc = Theme.accentRaw(), r = big ? 8 : 6;
		g.pose().pushMatrix();
		g.pose().translate(0, (1 - be) * 14 - k * 1.5f);
		if (k > 0.01f) dev.cry.client.gui.Ui.glow(g, x + 4, y + 4, w - 8, h - 8, 26, ColorUtil.withAlpha(acc, Math.round(150 * k * be)));
		dev.cry.client.gui.Ui.round(g, x, y, w, h, r, dev.cry.client.gui.Ui.mix(ColorUtil.withAlpha(0x171226, Math.round((big ? 190 : 150) * be)), ColorUtil.withAlpha(acc, Math.round(225 * be)), k));
		dev.cry.client.gui.Ui.ring(g, x, y, w, h, r, dev.cry.client.gui.Ui.mix(ColorUtil.withAlpha(0xFFFFFF, Math.round((big ? 60 : 38) * be)), ColorUtil.withAlpha(0xE4DBFF, Math.round(230 * be)), k));
		int tc = ColorUtil.withAlpha(big || hov ? 0xFFFFFF : 0xD9D4E8, Math.max(5, Math.round(255 * be)));
		Txt.menu(g, b.label, x + (w - Txt.mw(b.label)) / 2, y + (h - 8) / 2, tc, false);
		g.pose().popMatrix();
		hits.add(new Hit(x, y, x + w, y + h, b.action));
	}

	/** One slim row above the buttons, so it never covers the logo or the hands. */
	private void drawTip(GuiGraphicsExtractor g, int mx, int my) {
		boolean ec = !FabricLoader.getInstance().isModLoaded("entityculling");
		String t = "Want more FPS?";
		int w = 9 + Txt.mw(t) + 8 + Txt.mw("Get Sodium") + 10 + (ec ? 4 + Txt.mw("Get Entity Culling") + 10 : 0) + 18, h = 19;
		int x0 = (width - w) / 2, y0 = height - 24 - 18 - 6 - 22 - 8 - h;
		dev.cry.client.gui.Ui.card(g, x0, y0, w, h, 9, 0xD0110E1B);
		Txt.menu(g, t, x0 + 9, y0 + 6, 0xFFCFCADF, false);
		int bx = x0 + 9 + Txt.mw(t) + 8;
		bx += chip(g, "Get Sodium", bx, y0 + 3, mx, my, () -> Blaze3D.openUri(URI.create(dev.cry.client.module.performance.ModEntry.url("sodium")))) + 4;
		if (ec) chip(g, "Get Entity Culling", bx, y0 + 3, mx, my, () -> Blaze3D.openUri(URI.create(dev.cry.client.module.performance.ModEntry.url("entityculling"))));
		boolean xh = mx >= x0 + w - 15 && mx < x0 + w && my >= y0 && my < y0 + h;
		Txt.menu(g, "x", x0 + w - 12, y0 + 5, xh ? 0xFFFF6060 : 0xFF808090, false);
		hits.add(new Hit(x0 + w - 15, y0, x0 + w, y0 + h, () -> tipDismissed = true));
	}

	private int chip(GuiGraphicsExtractor g, String s, int x, int y, int mx, int my, Runnable r) {
		int w = Txt.mw(s) + 10;
		boolean h = mx >= x && mx < x + w && my >= y && my < y + 13;
		dev.cry.client.gui.Ui.round(g, x, y, w, 13, 4, h ? Theme.accent() : Theme.accentDim());
		Txt.menu(g, s, x + 5, y + 3, 0xFFFFFFFF, false);
		hits.add(new Hit(x, y, x + w, y + 13, r));
		return w;
	}

	/** A little on/off switch: "Vanilla menu". Flipping it swaps menus and remembers the choice. */
	public static int menuToggle(GuiGraphicsExtractor g, int x, int y, int mx, int my, boolean on) {
		String s = "Vanilla menu";
		int w = 20 + 4 + Txt.mw(s);
		boolean h = mx >= x && mx < x + w && my >= y - 2 && my < y + 10;
		dev.cry.client.gui.Ui.toggle(g, x, y - 1, dev.cry.client.gui.Ui.ease("vanillaSwitch", on ? 1 : 0, 14));
		Txt.menu(g, s, x + 24, y, h ? 0xFFFFFFFF : 0xA0FFFFFF, false);
		return w;
	}

	/** Flip between the Cry menu and the vanilla one. */
	public static void setVanilla(boolean vanilla) {
		var mod = ModuleManager.get(MainMenu.class);
		mod.vanilla.set(vanilla);
		var mc = net.minecraft.client.Minecraft.getInstance();
		mc.gui.setScreen(vanilla ? new TitleScreen() : new CryTitleScreen());
	}

	private int link(GuiGraphicsExtractor g, String s, int x, int y, int mx, int my, Runnable r) {
		int w = Txt.mw(s);
		boolean h = mx >= x && mx < x + w && my >= y - 1 && my < y + 10;
		Txt.menu(g, s, x, y, h ? Theme.accent() : 0xA0FFFFFF, false);
		if (h) g.fill(x, y + 9, x + w, y + 10, Theme.accent());
		hits.add(new Hit(x, y - 1, x + w, y + 10, r));
		return w;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
		int mx = (int) e.x(), my = (int) e.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (mx >= h.x0 && mx < h.x1 && my >= h.y0 && my < h.y1) {
				minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
				h.r.run();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (CryClient.OPEN_GUI != null && CryClient.OPEN_GUI.matches(e)) { minecraft.gui.setScreen(ClickGuiScreen.withIntro(this)); return true; }
		return super.keyPressed(e);
	}
}
