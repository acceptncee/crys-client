package dev.cry.client.module.client;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

/** Every color + font in the client, in one place. */
public class ThemeModule extends Module {
	public static final String[] FONTS = { "Poppins", "Inter", "Rubik", "JetBrains Mono", "Ubuntu", "Minecraft" };

	public final ModeSetting menuFont = add(new ModeSetting("Menu font", "Font used in the menus", "Poppins", FONTS));
	public final ModeSetting hudFont = add(new ModeSetting("HUD font", "Font used by HUD elements", "Poppins", FONTS));

	// menu colors
	public final ColorSetting accent = add(new ColorSetting("Accent", "Main theme color (highlights, enabled modules, sliders)", 0xFF7C5CFF));
	public final ColorSetting panel = add(new ColorSetting("Panel", "Panel background", 0xF0141418));
	public final ColorSetting header = add(new ColorSetting("Header", "Panel title bar", 0xFF0C0C10));
	public final ColorSetting text = add(new ColorSetting("Text", "Normal text", 0xFFE8E8F0));
	public final ColorSetting textDim = add(new ColorSetting("Dim text", "Descriptions and hints", 0xFF8E8E9E));
	public final ColorSetting enabledText = add(new ColorSetting("Enabled text", "Name color of modules that are on", 0xFF9C84FF));
	public final ColorSetting enabledRow = add(new ColorSetting("Enabled row", "Background of modules that are on", 0x287C5CFF));
	public final ColorSetting widget = add(new ColorSetting("Widgets", "Slider tracks, off switches, text boxes", 0xFF26262E));
	public final ColorSetting border = add(new ColorSetting("Borders", "Outlines", 0xFF2A2A34));
	public final ColorSetting dim = add(new ColorSetting("Background dim", "Darkening behind the menu", 0x60000000));

	// HUD overrides
	public final BoolSetting hudOverride = add(new BoolSetting("Same colors for all HUD", "Use the colors below for every HUD element", false));
	public final ColorSetting hudText = add(new ColorSetting("HUD text", "Value text color", 0xFFFFFFFF)).visibleWhen(hudOverride::get);
	public final ColorSetting hudLabel = add(new ColorSetting("HUD labels", "Label color (like 'FPS:')", 0xFFB9A8FF)).visibleWhen(hudOverride::get);
	public final ColorSetting hudBackground = add(new ColorSetting("HUD background", "Background box color", 0x80000000)).visibleWhen(hudOverride::get);

	public ThemeModule() {
		super("Theme", "Fonts and colors for the menu and HUD", Category.CLIENT);
		toggleable = false;
		add(new ActionSetting("Reset colors", "Put every color back to default", () -> {
			for (Setting<?> s : settings) if (s instanceof ColorSetting c) { c.reset(); c.rainbow = false; }
		}));
	}
}
