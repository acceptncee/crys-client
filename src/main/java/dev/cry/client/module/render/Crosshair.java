package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class Crosshair extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "Crosshair shape", "Cross", "Cross", "Cross + Dot", "Dot", "Circle", "T"));
	public final NumberSetting size = add(new NumberSetting("Length", "Arm length in screen pixels", 8, 1, 40, 1));
	public final NumberSetting gap = add(new NumberSetting("Gap", "Space in the middle, in screen pixels", 3, 0, 30, 1));
	public final NumberSetting thickness = add(new NumberSetting("Thickness", "Line thickness in screen pixels (1 = thinnest possible)", 2, 1, 10, 1));
	public final ColorSetting color = add(new ColorSetting("Color", "Crosshair color", 0xFFFFFFFF));
	public final ModeSetting blend = add(new ModeSetting("Blend", "Invert = flips the colors behind it like vanilla", "Normal", "Normal", "Invert"));
	public final BoolSetting outline = add(new BoolSetting("Outline", "Thin black outline", false));
	public final NumberSetting outlineWidth = add(new NumberSetting("Outline width", "Outline thickness in screen pixels", 1, 1, 4, 1)).visibleWhen(outline::get);
	public final BoolSetting targetColor = add(new BoolSetting("Color on target", "Change color when aiming at a mob/player", false));
	public final ColorSetting targetCol = add(new ColorSetting("Target color", "Color when aiming at an entity", 0xFFFF5555)).visibleWhen(targetColor::get);
	public final BoolSetting attackIndicator = add(new BoolSetting("Attack cooldown", "Show the attack recharge bar (uses your vanilla Attack Indicator setting)", true));
	public final BoolSetting thirdPerson = add(new BoolSetting("Show in 3rd person", "Keep it in F5", false));
	public Crosshair() { super("Crosshair", "Custom crosshair", Category.RENDER); }
}
