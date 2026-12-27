package dev.cry.client.sky;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.cry.client.CryClient;
import dev.cry.client.module.render.SkyChanger;
import dev.cry.client.setting.ColorSetting;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jspecify.annotations.Nullable;

/** Builds the texture for the custom sky (color, gradient, or user image) and keeps it up to date. */
public final class SkyTexture {
	private static @Nullable Tex texture;
	private static String key = "";
	private static long lastFileCheck = 0, lastModified = 0;
	/** Average color at the horizon, for fog matching (RGB). */
	public static int horizonColor = 0xFFFFFF;
	public static boolean ready = false;

	private SkyTexture() {}

	static final class Tex extends DynamicTexture {
		Tex(NativeImage img, boolean smooth) {
			super(() -> "cryclient sky", img);
			this.sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE,
				smooth ? FilterMode.LINEAR : FilterMode.NEAREST, smooth ? FilterMode.LINEAR : FilterMode.NEAREST, false);
		}
	}

	public static @Nullable DynamicTexture get() { return ready ? texture : null; }

	/** Called each client tick (render thread). Rebuilds when settings or the image file change. */
	public static void tick(SkyChanger s) {
		SkyImages.tick(s);
		String k = s.mode.get() + "|" + c(s.color) + c(s.top) + c(s.middle) + c(s.bottom) + s.horizon.get() + "|" + s.image.get() + "|" + s.mapping.get();
		long now = System.currentTimeMillis();
		if (s.mode.is("Image") && now - lastFileCheck > 2000) {
			lastFileCheck = now;
			try {
				Path p = SkyImages.dir().resolve(s.image.get());
				long m = Files.exists(p) ? Files.getLastModifiedTime(p).toMillis() : 0;
				if (m != lastModified) { lastModified = m; key = ""; }
			} catch (Exception ignored) {}
		}
		if (k.equals(key) && texture != null) return;
		key = k;
		rebuild(s);
	}

	private static String c(ColorSetting c) { return Integer.toHexString(c.get()); }

	private static void rebuild(SkyChanger s) {
		NativeImage img;
		boolean smooth = true;
		switch (s.mode.get()) {
			case "Color" -> {
				img = new NativeImage(1, 1, false);
				img.setPixel(0, 0, s.color.get() | 0xFF000000);
				horizonColor = s.color.get() & 0xFFFFFF;
			}
			case "Image" -> {
				img = loadImage(s);
				if (img == null) {
					img = new NativeImage(1, 1, false);
					img.setPixel(0, 0, 0xFF000000);
				}
				int row = s.mapping.is("Dome") ? img.getHeight() - 1 : img.getHeight() / 2;
				horizonColor = averageRow(img, row);
			}
			default -> {
				img = new NativeImage(1, 256, false);
				int t = s.top.get(), m = s.middle.get(), b = s.bottom.get();
				float soft = s.horizon.getFloat() / 100f;
				for (int y = 0; y < 256; y++) {
					float v = y / 255f; // 0 = up, 0.5 = horizon, 1 = down
					int col;
					if (v < 0.5f) {
						float f = smooth01(clamp((0.5f - v) / (0.5f * soft + 0.0001f)));
						col = lerp(m, t, f);
					} else {
						float f = smooth01(clamp((v - 0.5f) / (0.5f * soft + 0.0001f)));
						col = lerp(m, b, f);
					}
					img.setPixel(0, y, col | 0xFF000000);
				}
				horizonColor = m & 0xFFFFFF;
			}
		}
		if (texture != null) texture.close();
		texture = new Tex(img, smooth);
		ready = true;
	}

	private static @Nullable NativeImage loadImage(SkyChanger s) {
		String name = s.image.get();
		if (name.isEmpty()) return null;
		Path p = SkyImages.dir().resolve(name);
		if (!Files.exists(p)) { SkyImages.msg("Sky image not found: " + name); return null; }
		try (InputStream in = Files.newInputStream(p)) {
			NativeImage img = NativeImage.read(in);
			if (img.getWidth() > 8192 || img.getHeight() > 8192) {
				// keep GPU memory sane: downscale big panoramas
				int w = Math.min(8192, img.getWidth()), h = Math.max(1, img.getHeight() * w / img.getWidth());
				NativeImage small = new NativeImage(w, h, false);
				img.resizeSubRectTo(0, 0, img.getWidth(), img.getHeight(), small);
				img.close();
				img = small;
			}
			return img;
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't read sky image {}", p, e);
			SkyImages.msg("Couldn't read " + name + " (use a normal .png or .jpg)");
			return null;
		}
	}

	private static int averageRow(NativeImage img, int y) {
		long r = 0, g = 0, b = 0;
		int w = img.getWidth();
		for (int x = 0; x < w; x++) {
			int p = img.getPixel(x, Math.max(0, Math.min(img.getHeight() - 1, y)));
			r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255;
		}
		return (int) (r / w) << 16 | (int) (g / w) << 8 | (int) (b / w);
	}

	private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }
	private static float smooth01(float f) { return f * f * (3 - 2 * f); }

	private static int lerp(int a, int b, float f) {
		int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return (int) (ar + (br - ar) * f) << 16 | (int) (ag + (bg - ag) * f) << 8 | (int) (ab + (bb - ab) * f);
	}
}
