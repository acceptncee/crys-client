package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** ARGB color with an optional rainbow (chroma) mode. */
public class ColorSetting extends Setting<Integer> {
	public boolean rainbow = false;

	public ColorSetting(String name, String desc, int argb) { super(name, desc, argb); }

	public int color() {
		if (rainbow) {
			float hue = (System.currentTimeMillis() % 4000L) / 4000f;
			int rgb = dev.cry.client.util.ColorUtil.hsbToRgb(hue, 0.7f, 1f);
			return (value & 0xFF000000) | rgb;
		}
		return value;
	}

	public float[] hsb() {
		int v = value;
		return dev.cry.client.util.ColorUtil.rgbToHsb((v >> 16) & 255, (v >> 8) & 255, v & 255);
	}

	public int alpha() { return (value >>> 24) & 255; }

	public void setHsb(float h, float s, float b, int alpha) {
		int rgb = dev.cry.client.util.ColorUtil.hsbToRgb(h, s, b);
		value = ((alpha & 255) << 24) | rgb;
	}

	@Override public JsonElement save() { return new JsonPrimitive(String.format("#%08X", value) + (rainbow ? "R" : "")); }

	@Override public void load(JsonElement e) {
		if (!e.isJsonPrimitive()) return;
		String s = e.getAsString();
		rainbow = s.endsWith("R");
		if (rainbow) s = s.substring(0, s.length() - 1);
		try { value = (int) Long.parseLong(s.replace("#", ""), 16); } catch (NumberFormatException ignored) {}
	}
}
