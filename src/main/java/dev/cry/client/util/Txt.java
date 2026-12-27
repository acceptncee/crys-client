package dev.cry.client.util;

import dev.cry.client.ModuleManager;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Draws text in the font picked in the Theme module. */
public final class Txt {
	private Txt() {}

	public static Style style(String fontName) {
		if (fontName == null || fontName.equals("Minecraft")) return Style.EMPTY;
		String id = fontName.toLowerCase(Locale.ROOT).replace(' ', '_');
		return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("cryclient", id)));
	}

	private static Font font() { return Minecraft.getInstance().font; }

	private static String menuFont() { return ModuleManager.THEME == null ? "Minecraft" : ModuleManager.THEME.menuFont.get(); }
	private static String hudFont() { return ModuleManager.THEME == null ? "Minecraft" : ModuleManager.THEME.hudFont.get(); }

	public static Component menuC(String s) { return Component.literal(s).withStyle(style(menuFont())); }
	public static Component hudC(String s) { return Component.literal(s).withStyle(style(hudFont())); }

	/** Menu text. Returns its width. */
	public static int menu(GuiGraphicsExtractor g, String s, int x, int y, int color, boolean shadow) {
		Component c = menuC(s);
		g.text(font(), c, x, y, color, shadow);
		return font().width(c);
	}

	public static int mw(String s) { return font().width(menuC(s)); }

	/** HUD text. Returns its width. */
	public static int hud(GuiGraphicsExtractor g, String s, int x, int y, int color, boolean shadow) {
		Component c = hudC(s);
		g.text(font(), c, x, y, color, shadow);
		return font().width(c);
	}

	public static int hw(String s) { return font().width(hudC(s)); }

	/** Cut the end off a string so it fits ("Deep night sk..."). */
	public static String fitMenuEnd(String s, int width) {
		if (mw(s) <= width) return s;
		while (s.length() > 1 && mw(s + "...") > width) s = s.substring(0, s.length() - 1);
		return s.trim() + "...";
	}

	/** Cut a string so it fits in the menu font. */
	public static String fitMenu(String s, int width) {
		if (mw(s) <= width) return s;
		while (s.length() > 1 && mw("..." + s) > width) s = s.substring(1);
		return "..." + s;
	}
}
