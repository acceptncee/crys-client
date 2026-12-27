package dev.cry.client.util;

public final class ColorUtil {
	private ColorUtil() {}

	public static int hsbToRgb(float h, float s, float v) {
		h = (h % 1f + 1f) % 1f;
		int i = (int) (h * 6f);
		float f = h * 6f - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
		float r, g, b;
		switch (i % 6) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
	}

	public static float[] rgbToHsb(int r, int g, int b) {
		float rf = r / 255f, gf = g / 255f, bf = b / 255f;
		float max = Math.max(rf, Math.max(gf, bf)), min = Math.min(rf, Math.min(gf, bf));
		float d = max - min, h = 0f;
		if (d != 0) {
			if (max == rf) h = ((gf - bf) / d) % 6f;
			else if (max == gf) h = (bf - rf) / d + 2f;
			else h = (rf - gf) / d + 4f;
			h /= 6f;
			if (h < 0) h += 1f;
		}
		return new float[] { h, max == 0 ? 0 : d / max, max };
	}

	public static int withAlpha(int rgb, int a) { return (a & 255) << 24 | (rgb & 0xFFFFFF); }

	public static int mul(int argb, float f) {
		int a = argb >>> 24, r = (int) (((argb >> 16) & 255) * f), g = (int) (((argb >> 8) & 255) * f), b = (int) ((argb & 255) * f);
		return a << 24 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
	}

	/** Green -> yellow -> red by fraction remaining (1 = full). */
	public static int durability(float frac) {
		frac = Math.max(0, Math.min(1, frac));
		return 0xFF000000 | hsbToRgb(frac / 3f, 0.85f, 1f);
	}
}
