package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;
import dev.cry.client.setting.ColorSetting;
import dev.cry.client.setting.NumberSetting;
import net.minecraft.client.renderer.fog.FogData;

/** Thick, colored distance fog you can tune (misty grey, spooky red, sunset orange...). Applied in FogRendererMixin. */
public class CustomFog extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", "Fog color", 0xFFA3A8AE));
	public final NumberSetting start = add(new NumberSetting("Start", "How far away the fog begins (blocks)", 0, 0, 256, 1));
	public final NumberSetting end = add(new NumberSetting("End", "Where the fog becomes completely solid (blocks)", 110, 8, 512, 2));
	public final NumberSetting strength = add(new NumberSetting("Color strength", "How much your color replaces Minecraft's fog color (%)", 100, 0, 100, 5));
	public final BoolSetting sky = add(new BoolSetting("Fog the sky", "The sky fades into the fog too, like in the screenshot", true));
	public final BoolSetting clouds = add(new BoolSetting("Fog clouds", "Clouds fade into the fog", true));
	public final BoolSetting night = add(new BoolSetting("Darker at night", "Follow Minecraft's day/night brightness so the fog isn't glowing at night", true));
	public final NumberSetting nightBrightness = add(new NumberSetting("Night brightness", "How bright the fog stays at night (%). Low = black void, high = glowing mist", 40, 5, 100, 5)).visibleWhen(night::get);

	public CustomFog() { super("Custom Fog", "Thick, colored fog you can configure", Category.RENDER); }

	public void apply(FogData fog) {
		float s = start.getFloat(), e = Math.max(s + 1, end.getFloat());
		fog.environmentalStart = s;
		fog.environmentalEnd = e;
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, e);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, e + 1);
		if (sky.get()) fog.skyEnd = 0; // the whole sky turns into fog
		if (clouds.get()) fog.cloudEnd = Math.min(fog.cloudEnd, e * 2);

		int c = color.color();
		float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
		var v = fog.color;
		if (night.get()) {
			// vanilla daytime fog is ~0.7 bright; scale ours by how bright Minecraft's is right now
			float lum = 0.299f * v.x() + 0.587f * v.y() + 0.114f * v.z();
			float floor = nightBrightness.getFloat() / 100f;
			float k = Math.max(floor, Math.min(1f, lum / 0.7f));
			r *= k; g *= k; b *= k;
		}
		float t = strength.getFloat() / 100f;
		v.set(v.x() + (r - v.x()) * t, v.y() + (g - v.y()) * t, v.z() + (b - v.z()) * t, v.w());
	}
}
