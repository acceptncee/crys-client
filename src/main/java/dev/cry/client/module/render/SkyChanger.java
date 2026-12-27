package dev.cry.client.module.render;

import com.mojang.blaze3d.Blaze3D;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import dev.cry.client.sky.SkyImages;
import dev.cry.client.sky.SkyTexture;

/** Replace the sky with a solid color, a gradient, or any image from your PC. */
public class SkyChanger extends Module {
	public final ModeSetting mode = add(new ModeSetting("Sky", "What the sky looks like", "Gradient", "Color", "Gradient", "Image"));

	public final ColorSetting color = add(new ColorSetting("Sky color", "The whole sky", 0xFF6A4CFF)).visibleWhen(() -> mode.is("Color"));

	public final ColorSetting top = add(new ColorSetting("Top color", "Straight up", 0xFF1B1038)).visibleWhen(() -> mode.is("Gradient"));
	public final ColorSetting middle = add(new ColorSetting("Horizon color", "At the horizon", 0xFFE0609E)).visibleWhen(() -> mode.is("Gradient"));
	public final ColorSetting bottom = add(new ColorSetting("Bottom color", "Straight down (below the horizon)", 0xFF2A1440)).visibleWhen(() -> mode.is("Gradient"));
	public final NumberSetting horizon = add(new NumberSetting("Horizon blend", "How soft the horizon is", 35, 5, 100, 5)).visibleWhen(() -> mode.is("Gradient"));

	public final TextSetting image = add(new TextSetting("Image file", "File name inside the skies folder", "", 128)).visibleWhen(() -> mode.is("Image"));
	public final ModeSetting mapping = add(new ModeSetting("Image mapping", "Panorama = 360° image wraps all around. Dome = image only covers the top half.", "Panorama", "Panorama", "Dome")).visibleWhen(() -> mode.is("Image"));

	public final NumberSetting rotation = add(new NumberSetting("Rotation", "Turn the sky", 0, 0, 360, 5));
	public final NumberSetting spin = add(new NumberSetting("Spin speed", "Slowly rotate the sky (degrees per second)", 0, 0, 10, 0.25));
	public final BoolSetting sun = add(new BoolSetting("Sun & moon", "Keep the vanilla sun and moon", true));
	public final BoolSetting stars = add(new BoolSetting("Stars", "Keep the stars at night", true));
	public final BoolSetting sunset = add(new BoolSetting("Sunrise glow", "Keep the orange sunrise/sunset glow", false));
	public final BoolSetting dayNight = add(new BoolSetting("Darken at night", "Sky gets darker at night", true));
	public final NumberSetting nightDarkness = add(new NumberSetting("Night darkness", "How dark it gets at night", 70, 0, 95, 5)).visibleWhen(dayNight::get);
	public final BoolSetting matchFog = add(new BoolSetting("Match fog", "Tint the distance fog to match your sky", true));
	public final BoolSetting inEnd = add(new BoolSetting("Use in the End", "Replace the End sky too", false));

	public SkyChanger() {
		super("Sky Changer", "Change the sky to a color, a gradient, or an image from your PC", Category.RENDER);
		add(new ActionSetting("Browse for image...", "Pick a picture from your PC (it gets copied into the skies folder)", () -> SkyImages.browse(this))).visibleWhen(() -> mode.is("Image"));
		add(new ActionSetting("Next image in folder", "Cycle through images in the skies folder", () -> SkyImages.next(this))).visibleWhen(() -> mode.is("Image"));
		add(new ActionSetting("Open skies folder", "Drop .png / .jpg files in here", () -> Blaze3D.openPath(SkyImages.dir()))).visibleWhen(() -> mode.is("Image"));
	}

	@Override
	public void onTick() { SkyTexture.tick(this); }
}
