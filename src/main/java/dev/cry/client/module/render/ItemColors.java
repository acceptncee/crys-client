package dev.cry.client.module.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.gui.ClickGuiScreen;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import dev.cry.client.util.ColorUtil;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;

/**
 * Recolors / desaturates armor and tool textures while the game loads them, so it shows
 * everywhere: in hand, in inventories, and on anyone wearing the armor (only on your screen).
 */
public class ItemColors extends Module {
	public final BoolSetting armor = add(new BoolSetting("Armor", "Recolor armor (items and when worn)", true));
	public final BoolSetting tools = add(new BoolSetting("Tools & swords", "Recolor swords, pickaxes, axes, shovels, hoes, spears", true));
	public final BoolSetting weapons = add(new BoolSetting("Bows, tridents, maces", "Recolor other weapons", false));

	public final BoolSetting diamond = add(new BoolSetting("Diamond", "Affect diamond gear", true));
	public final BoolSetting netherite = add(new BoolSetting("Netherite", "Affect netherite gear", true));
	public final BoolSetting iron = add(new BoolSetting("Iron", "Affect iron gear", true));
	public final BoolSetting gold = add(new BoolSetting("Gold", "Affect gold gear", true));
	public final BoolSetting chainmail = add(new BoolSetting("Chainmail", "Affect chainmail armor", true));
	public final BoolSetting copper = add(new BoolSetting("Copper", "Affect copper gear", true));
	public final BoolSetting basic = add(new BoolSetting("Wood & stone", "Affect wooden and stone tools", false));

	public final ModeSetting mode = add(new ModeSetting("Mode", "Tint = blend toward a color. Hue shift = rotate the colors.", "Tint", "Tint", "Hue shift", "Adjust only"));
	public final ColorSetting tint = add(new ColorSetting("Tint color", "Color to blend toward", 0xFFB07CFF)).visibleWhen(() -> mode.is("Tint"));
	public final NumberSetting strength = add(new NumberSetting("Tint strength", "How much of the tint color", 60, 0, 100, 5)).visibleWhen(() -> mode.is("Tint"));
	public final NumberSetting hue = add(new NumberSetting("Hue shift", "Rotate colors around the color wheel", 120, -180, 180, 5)).visibleWhen(() -> mode.is("Hue shift"));
	public final NumberSetting saturation = add(new NumberSetting("Saturation", "0% = black & white, 100% = normal, 200% = extra vivid", 100, 0, 200, 5));
	public final NumberSetting brightness = add(new NumberSetting("Brightness", "100% = normal", 100, 30, 200, 5));

	private static final Pattern TOOL = Pattern.compile("item/(wooden|stone|copper|iron|golden|diamond|netherite)_(sword|pickaxe|axe|shovel|hoe|spear)(_in_hand)?");
	private static final Pattern ARMOR_ITEM = Pattern.compile("item/(chainmail|copper|iron|golden|diamond|netherite)_(helmet|chestplate|leggings|boots)");
	private static final Pattern ARMOR_WORN = Pattern.compile("textures/entity/equipment/humanoid(_leggings)?/(chainmail|copper|iron|gold|diamond|netherite)\\.png");
	private static final Pattern WEAPON = Pattern.compile("item/(bow|bow_pulling_\\d|crossbow|crossbow_pulling_\\d|crossbow_arrow|crossbow_firework|trident|mace)");

	public ItemColors() {
		super("Item Colors", "Recolor or desaturate armor and tools. Turning it on/off or clicking Apply reloads textures.", Category.RENDER);
		add(new ActionSetting("Apply", "Reload textures with these settings (takes a few seconds)", ItemColors::reload));
	}

	private static void reload() {
		if (mc.gui.overlay() == null) mc.reloadResourcePacks();
	}

	@Override protected void onEnable() { if (mc.gui.screen() instanceof ClickGuiScreen) reload(); }
	@Override protected void onDisable() { if (mc.gui.screen() instanceof ClickGuiScreen) reload(); }

	public boolean matches(Identifier id) {
		if (!isEnabled() || !id.getNamespace().equals("minecraft")) return false;
		String p = id.getPath();
		Matcher m;
		if (tools.get() && (m = TOOL.matcher(p)).matches()) return material(m.group(1));
		if (armor.get() && (m = ARMOR_ITEM.matcher(p)).matches()) return material(m.group(1));
		if (armor.get() && (m = ARMOR_WORN.matcher(p)).matches()) return material(m.group(2));
		if (weapons.get() && WEAPON.matcher(p).matches()) return true;
		return false;
	}

	private boolean material(String mat) {
		return switch (mat) {
			case "diamond" -> diamond.get();
			case "netherite" -> netherite.get();
			case "iron" -> iron.get();
			case "golden", "gold" -> gold.get();
			case "chainmail" -> chainmail.get();
			case "copper" -> copper.get();
			case "wooden", "stone" -> basic.get();
			default -> false;
		};
	}

	/** Recolor an image in place. */
	public void process(NativeImage img) {
		float sat = saturation.getFloat() / 100f, bri = brightness.getFloat() / 100f;
		float str = strength.getFloat() / 100f, shift = hue.getFloat() / 360f;
		int tc = tint.get();
		float[] tintHsb = ColorUtil.rgbToHsb((tc >> 16) & 255, (tc >> 8) & 255, tc & 255);
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				int argb = img.getPixel(x, y);
				int a = argb >>> 24;
				if (a == 0) continue;
				float[] hsb = ColorUtil.rgbToHsb((argb >> 16) & 255, (argb >> 8) & 255, argb & 255);
				float h = hsb[0], s = hsb[1], v = hsb[2];
				if (mode.is("Hue shift")) {
					h = (h + shift + 1f) % 1f;
				} else if (mode.is("Tint")) {
					// keep the shading (brightness), move hue/saturation toward the tint color
					h = lerpHue(h, tintHsb[0], s < 0.08f ? 1f : str);
					s = s + (tintHsb[1] - s) * str;
				}
				s = Math.min(1f, s * sat);
				v = Math.min(1f, v * bri);
				img.setPixel(x, y, (a << 24) | ColorUtil.hsbToRgb(h, s, v));
			}
		}
	}

	private static float lerpHue(float a, float b, float t) {
		float d = b - a;
		if (d > 0.5f) d -= 1f;
		if (d < -0.5f) d += 1f;
		return (a + d * t + 1f) % 1f;
	}
}
