package dev.cry.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.cry.client.util.ColorUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Drawing kit shared by every Cry menu: anti-aliased rounded boxes, hairline outlines, soft glows and eased hover values.
 * Corner masks are generated once per radius at the real pixel size, so they stay sharp at any GUI scale.
 */
public final class Ui {
	private Ui() {}

	/** A texture we fill ourselves, sampled smoothly when stretched. */
	public static final class SmoothTexture extends DynamicTexture {
		public SmoothTexture(String label, NativeImage img) {
			super(() -> label, img);
			this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}
	}

	private interface Alpha { float at(float x, float y); }
	private static final Map<String, Identifier> MASKS = new HashMap<>();

	private static Identifier mask(String key, int size, Alpha f) {
		return MASKS.computeIfAbsent(key, k -> {
			NativeImage img = new NativeImage(size, size, false);
			for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
				int a = Math.round(255 * Math.max(0, Math.min(1, f.at(x + 0.5f, y + 0.5f))));
				img.setPixel(x, y, (a << 24) | 0xFFFFFF);
			}
			Identifier id = Identifier.fromNamespaceAndPath("cryclient", "ui/" + k);
			Minecraft.getInstance().getTextureManager().register(id, new SmoothTexture("cry ui " + k, img));
			return id;
		});
	}

	private static int scale() { return Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale())); }
	private static float hyp(float x, float y) { return (float) Math.sqrt(x * x + y * y); }

	private static void corners(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h, int r, int px, int size, int col) {
		g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 0, r, r, px, px, size, size, col);
		g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, size - px, 0, r, r, px, px, size, size, col);
		g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0, size - px, r, r, px, px, size, size, col);
		g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + h - r, size - px, size - px, r, r, px, px, size, size, col);
	}

	/** Filled rounded box. */
	public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int col) {
		if (w <= 0 || h <= 0 || (col >>> 24) == 0) return;
		r = Math.min(r, Math.min(w, h) / 2);
		if (r <= 0) { g.fill(x, y, x + w, y + h, col); return; }
		int px = r * scale(), n = px * 2;
		corners(g, mask("r" + px, n, (a, b) -> px - hyp(a - px, b - px) + 0.5f), x, y, w, h, r, px, n, col);
		g.fill(x + r, y, x + w - r, y + h, col);
		g.fill(x, y + r, x + r, y + h - r, col);
		g.fill(x + w - r, y + r, x + w, y + h - r, col);
	}

	/** Rounded on top, square below (panel headers). */
	public static void roundTop(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int col) {
		int px = r * scale(), n = px * 2;
		Identifier t = mask("r" + px, n, (a, b) -> px - hyp(a - px, b - px) + 0.5f);
		g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 0, r, r, px, px, n, n, col);
		g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, px, 0, r, r, px, px, n, n, col);
		g.fill(x + r, y, x + w - r, y + r, col);
		g.fill(x, y + r, x + w, y + h, col);
	}

	/** Thin rounded outline, about half a GUI pixel thick so it reads as a hairline. */
	public static void ring(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int col) {
		if (w <= 0 || h <= 0 || (col >>> 24) == 0) return;
		r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
		int s = scale(), th = Math.max(1, s / 2), px = r * s, n = px * 2;
		corners(g, mask("o" + px + "_" + th, n, (a, b) -> {
			float d = hyp(a - px, b - px);
			return Math.max(0, Math.min(1, px - d + 0.5f)) - Math.max(0, Math.min(1, px - th - d + 0.5f));
		}), x, y, w, h, r, px, n, col);
		float t = th / (float) s;
		rect(g, x + r, y, w - 2 * r, t, col); rect(g, x + r, y + h - t, w - 2 * r, t, col);
		rect(g, x, y + r, t, h - 2 * r, col); rect(g, x + w - t, y + r, t, h - 2 * r, col);
	}

	/** Box with fractional position and size, for smooth movement. */
	public static void rect(GuiGraphicsExtractor g, float x, float y, float w, float h, int col) {
		if (w <= 0 || h <= 0) return;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(w, h);
		g.fill(0, 0, 1, 1, col);
		g.pose().popMatrix();
	}

	/** Soft light (or shadow, with a dark color) that spreads out from a box. */
	public static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int spread, int col) {
		if ((col >>> 24) == 0) return;
		int n = 64, half = 32;
		Identifier t = mask("glow", n, (a, b) -> {
			float d = Math.min(1, hyp(a - half, b - half) / half), k = 1 - d;
			return k * k * (3 - 2 * k);
		});
		int s = spread, x0 = x - s / 2, y0 = y - s / 2, x1 = x + w + s / 2, y1 = y + h + s / 2;
		s = Math.min(s, Math.min(x1 - x0, y1 - y0) / 2);
		int iw = x1 - x0 - 2 * s, ih = y1 - y0 - 2 * s;
		corners(g, t, x0, y0, x1 - x0, y1 - y0, s, half, n, col);
		if (iw > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, t, x0 + s, y0, half, 0, iw, s, 1, half, n, n, col);
			g.blit(RenderPipelines.GUI_TEXTURED, t, x0 + s, y1 - s, half, half, iw, s, 1, half, n, n, col);
		}
		if (ih > 0) {
			g.blit(RenderPipelines.GUI_TEXTURED, t, x0, y0 + s, 0, half, s, ih, half, 1, n, n, col);
			g.blit(RenderPipelines.GUI_TEXTURED, t, x1 - s, y0 + s, half, half, s, ih, half, 1, n, n, col);
		}
		if (iw > 0 && ih > 0) g.fill(x0 + s, y0 + s, x1 - s, y1 - s, col);
	}

	/** Soft round light at a fractional position. */
	public static void orb(GuiGraphicsExtractor g, float cx, float cy, float r, int col) {
		g.pose().pushMatrix();
		g.pose().translate(cx - r, cy - r);
		g.pose().scale(r / 8f, r / 8f);
		glow(g, 4, 4, 8, 8, 8, col);
		g.pose().popMatrix();
	}

	/** Standard card: shadow, body, a lit top edge and a hairline border. */
	public static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int body) {
		glow(g, x + 1, y + 3, w - 2, h - 2, 14, Theme.fade(0x70000000));
		round(g, x, y, w, h, r, body);
		ring(g, x, y, w, h, r, Theme.fade(0x24FFFFFF));
	}

	/** Pill switch; k is 0 (off) to 1 (on) and may be anything between while it slides. */
	public static void toggle(GuiGraphicsExtractor g, int x, int y, float k) {
		int w = 20, h = 10;
		if (k > 0.02f) glow(g, x + 2, y + 2, w - 4, h - 4, 10, ColorUtil.withAlpha(Theme.accentRaw(), Math.round(110 * k * Theme.alpha)));
		round(g, x, y, w, h, 5, mix(Theme.widget(), Theme.accent(), k));
		g.pose().pushMatrix();
		g.pose().translate(x + 1 + k * (w - h), y + 1);
		round(g, 0, 0, 8, 8, 4, mix(Theme.textDim(), Theme.fade(0xFFFFFFFF), k));
		g.pose().popMatrix();
	}

	/** Slider track with a glowing round knob; f is 0..1. */
	public static void slider(GuiGraphicsExtractor g, int x0, int x1, int y, double f, float hover) {
		float w = (x1 - x0) * (float) Math.max(0, Math.min(1, f));
		round(g, x0, y, x1 - x0, 4, 2, Theme.widget());
		if (w >= 4) round(g, x0, y, Math.round(w), 4, 2, Theme.accent());
		g.pose().pushMatrix();
		g.pose().translate(x0 + w, y + 2);
		float s = 1f + 0.25f * hover;
		g.pose().scale(s, s);
		glow(g, -3, -3, 6, 6, 8, ColorUtil.withAlpha(Theme.accentRaw(), Math.round((70 + 120 * hover) * Theme.alpha)));
		round(g, -4, -4, 8, 8, 4, Theme.fade(0xFFFFFFFF));
		g.pose().popMatrix();
	}

	public static int mix(int a, int b, float t) {
		t = Math.max(0, Math.min(1, t));
		int o = 0;
		for (int s = 24; s >= 0; s -= 8) {
			int p = (a >>> s) & 255, q = (b >>> s) & 255;
			o |= Math.round(p + (q - p) * t) << s;
		}
		return o;
	}

	// ------------------------------------------------------------ eased values

	private static final class Val { float v; long t; }
	private static final Map<String, Val> VALS = new HashMap<>();

	/** Moves smoothly toward the target; one value per key. The first call starts at the target. */
	public static float ease(String key, float target, float speed) {
		long now = System.nanoTime();
		if (VALS.size() > 4000) VALS.clear();
		Val v = VALS.get(key);
		if (v == null) { v = new Val(); v.v = target; v.t = now; VALS.put(key, v); return target; }
		float dt = Math.min(0.1f, (now - v.t) / 1e9f);
		v.t = now;
		if (dev.cry.client.ModuleManager.CLICK_GUI != null && !dev.cry.client.ModuleManager.CLICK_GUI.animations.get()) return v.v = target;
		v.v += (target - v.v) * (1 - (float) Math.exp(-dt * speed));
		if (Math.abs(target - v.v) < 0.003f) v.v = target;
		return v.v;
	}

	public static float hover(String key, boolean on) { return ease(key, on ? 1 : 0, 16); }
}
