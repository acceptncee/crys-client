package dev.cry.client.cosmetics;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.CryClient;
import dev.cry.client.progress.Progress;
import dev.cry.client.util.ColorUtil;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Draws the cape textures in code (high-res 512x256), plus custom capes from your own images. */
public final class CapeTextures {
	private static final int S = 8; // scale over the vanilla 64x32 layout
	private static final Map<String, Identifier> cache = new HashMap<>();
	private static String customLoaded = "";

	private CapeTextures() {}

	public static Path customDir() {
		Path d = FabricLoader.getInstance().getConfigDir().resolve("cryclient").resolve("capes");
		try { Files.createDirectories(d); } catch (Exception ignored) {}
		return d;
	}

	public static @Nullable Identifier get(String id) {
		if (id == null || id.isEmpty()) return null;
		Cosmetic c = Cosmetics.get(id);
		if (c == null) return null;
		if (id.equals("cape_custom")) return custom();
		if (PAINTED.contains(id)) return painted(id);
		return cache.computeIfAbsent(id, k -> register(k, generate(c)));
	}

	/** Hand-painted 1024x512 capes shipped as PNGs in the mod's assets. */
	private static final java.util.Set<String> PAINTED = java.util.Set.of(
			"cape_flame", "cape_ocean", "cape_mint", "cape_sakura", "cape_checker", "cape_rainbow", "cape_galaxy", "cape_gold",
			"cape_aurora", "cape_thunder", "cape_frost", "cape_enchanted");

	private static Identifier painted(String id) {
		return Identifier.fromNamespaceAndPath("cryclient", "textures/cape/" + id + ".png");
	}

	/** Pixels per vanilla cape unit for the texture this cape uses (for drawing thumbnails). */
	public static int scale(String id) { return PAINTED.contains(id) ? 16 : S; }

	private static Identifier register(String id, NativeImage img) {
		Identifier tex = Identifier.fromNamespaceAndPath("cryclient", "cape/" + id);
		Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(() -> "cryclient " + id, img));
		return tex;
	}

	private static @Nullable Identifier custom() {
		String file = Progress.get().customCapeFile;
		if (file == null || file.isEmpty()) return cache.computeIfAbsent("cape_cry", k -> register(k, generate(Cosmetics.get("cape_cry"))));
		if (file.equals(customLoaded) && cache.containsKey("cape_custom")) return cache.get("cape_custom");
		customLoaded = file;
		try {
			NativeImage src = NativeImage.read(Files.readAllBytes(customDir().resolve(file)));
			NativeImage img = new NativeImage(64 * S, 32 * S, true);
			int edge = averageColor(src);
			for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) img.setPixel(x, y, edge);
			blitFace(src, img, 1, 1, 10, 16, false);   // outside of the cape
			blitFace(src, img, 12, 1, 10, 16, true);   // inside
			blitFace(src, img, 22, 0, 24, 22, false);  // elytra
			src.close();
			Identifier id = register("cape_custom_" + Math.abs(file.hashCode()), img);
			cache.put("cape_custom", id);
			return id;
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't load custom cape {}", file, e);
			return null;
		}
	}

	private static void blitFace(NativeImage src, NativeImage dst, int fx, int fy, int fw, int fh, boolean mirror) {
		int dw = fw * S, dh = fh * S;
		// cover-fit crop from the source image
		float tr = (float) fw / fh, sr = (float) src.getWidth() / src.getHeight();
		int sw = src.getWidth(), sh = src.getHeight(), sx0 = 0, sy0 = 0;
		if (sr > tr) { sw = Math.round(src.getHeight() * tr); sx0 = (src.getWidth() - sw) / 2; } else { sh = Math.round(src.getWidth() / tr); sy0 = (src.getHeight() - sh) / 2; }
		for (int y = 0; y < dh; y++) for (int x = 0; x < dw; x++) {
			int sx = sx0 + (mirror ? dw - 1 - x : x) * sw / dw, sy = sy0 + y * sh / dh;
			dst.setPixel(fx * S + x, fy * S + y, 0xFF000000 | src.getPixel(sx, sy));
		}
	}

	private static int averageColor(NativeImage img) {
		long r = 0, g = 0, b = 0; int n = 0;
		for (int y = 0; y < img.getHeight(); y += 4) for (int x = 0; x < img.getWidth(); x += 4) {
			int p = img.getPixel(x, y); r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255; n++;
		}
		n = Math.max(1, n);
		return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
	}

	public static void clearCustom() { cache.remove("cape_custom"); customLoaded = ""; }

	// ------------------------------------------------------------ generated designs

	private static NativeImage generate(Cosmetic c) {
		NativeImage img = new NativeImage(64 * S, 32 * S, true);
		int edge = ColorUtil.mul(c.color1(), 0.7f) | 0xFF000000;
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) img.setPixel(x, y, edge);
		paintFace(img, c, 1, 1, 10, 16, false);
		paintFace(img, c, 12, 1, 10, 16, true);
		paintFace(img, c, 22, 0, 24, 22, false);
		return img;
	}

	private static void paintFace(NativeImage img, Cosmetic c, int fx, int fy, int fw, int fh, boolean mirror) {
		int w = fw * S, h = fh * S;
		Random r = new Random(c.id().hashCode() + fx);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			float u = (mirror ? w - 1 - x : x) / (float) w, v = y / (float) h;
			img.setPixel(fx * S + x, fy * S + y, 0xFF000000 | pattern(c, u, v, fw, fh));
		}
		// sprinkle extras (stars/petals)
		if (c.id().equals("cape_midnight") || c.id().equals("cape_galaxy")) {
			for (int i = 0; i < w * h / 180; i++) {
				int x = r.nextInt(w), y = r.nextInt(h), s = r.nextInt(3) == 0 ? 2 : 1;
				int col = r.nextBoolean() ? 0xFFFFFFFF : (0xFF000000 | c.color2());
				for (int a = 0; a < s; a++) for (int b = 0; b < s; b++) if (x + a < w && y + b < h) img.setPixel(fx * S + x + a, fy * S + y + b, col);
			}
		}
		if (c.id().equals("cape_sakura")) {
			for (int i = 0; i < w * h / 500; i++) {
				int x = r.nextInt(w - 4), y = r.nextInt(h - 4);
				for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) if ((a + b) % 3 != 2) img.setPixel(fx * S + x + a, fy * S + y + b, 0xFF000000 | c.color2());
			}
		}
		if (c.id().equals("cape_cry") && fw == 10) drawTear(img, fx * S + w / 2, fy * S + h * 2 / 5, w / 3);
	}

	private static int pattern(Cosmetic c, float u, float v, int fw, int fh) {
		int a = c.color1(), b = c.color2();
		return switch (c.id()) {
			case "cape_cry" -> lerp(a, b, v * 0.9f);
			case "cape_midnight" -> lerp(a, 0x05030C, v * 0.8f);
			case "cape_flame" -> {
				float n = noise(u * 6, v * 10 - (u * 3)) * 0.35f;
				yield lerp(b, a, clamp(v + n - 0.1f));
			}
			case "cape_ocean" -> {
				float wave = (float) Math.sin((v * 14 + Math.sin(u * 6) * 1.2) ) * 0.5f + 0.5f;
				yield lerp(a, b, wave * 0.7f + v * 0.3f);
			}
			case "cape_mint" -> ((u + v * 0.6f) % 0.5f) < 0.06f ? b : a;
			case "cape_sakura" -> lerp(a, 0xFFFFFF, v * 0.35f);
			case "cape_checker" -> (((int) (u * fw / 2f)) + ((int) (v * fh / 2f))) % 2 == 0 ? a : b;
			case "cape_rainbow" -> ColorUtil.hsbToRgb(v * 0.85f, 0.75f, 1f);
			case "cape_galaxy" -> {
				float n = noise(u * 4, v * 6) * 0.7f + noise(u * 9 + 3, v * 12) * 0.3f;
				yield lerp(lerp(0x07031A, a, clamp(n * 1.4f)), b, clamp((n - 0.55f) * 2.5f));
			}
			case "cape_gold" -> {
				boolean border = u < 0.08f || u > 0.92f || v < 0.05f || v > 0.95f;
				float shine = (float) Math.max(0, 1 - Math.abs((u + v) - 0.9) * 6);
				yield border ? b : lerp(a, 0xFFF6C8, shine * 0.8f);
			}
			default -> lerp(a, b, v);
		};
	}

	private static void drawTear(NativeImage img, int cx, int cy, int size) {
		for (int y = -size; y <= size; y++) for (int x = -size; x <= size; x++) {
			float fy = (y + size) / (2f * size); // 0 top .. 1 bottom
			float halfW = fy < 0.55f ? fy / 0.55f * size * 0.6f : (float) Math.sqrt(Math.max(0, 1 - Math.pow((fy - 0.72f) / 0.28f, 2))) * size * 0.6f;
			if (Math.abs(x) <= halfW && cy + y >= 0 && cy + y < img.getHeight()) img.setPixel(cx + x, cy + y, 0xFFFFFFFF);
		}
	}

	private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }

	private static int lerp(int a, int b, float f) {
		f = clamp(f);
		int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return (int) (ar + (br - ar) * f) << 16 | (int) (ag + (bg - ag) * f) << 8 | (int) (ab + (bb - ab) * f);
	}

	/** Cheap smooth value noise, 0..1. */
	private static float noise(float x, float y) {
		int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
		float xf = x - xi, yf = y - yi;
		float a = hash(xi, yi), b = hash(xi + 1, yi), c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
		float u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf);
		return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
	}

	private static float hash(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
	}
}
