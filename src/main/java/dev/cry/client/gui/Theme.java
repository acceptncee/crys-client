package dev.cry.client.gui;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.client.ThemeModule;
import dev.cry.client.util.ColorUtil;

/** Colors used by the Cry Client menus, driven by the Theme module. */
public final class Theme {
	private Theme() {}

	public static float alpha = 1f;

	private static ThemeModule t() { return ModuleManager.THEME; }

	public static int accentRaw() { return t().accent.color(); }
	public static int accent() { return fade(accentRaw()); }
	public static int accentDim() { return fade(ColorUtil.withAlpha(ColorUtil.mul(accentRaw(), 0.55f), 255)); }
	public static int panel() { return fade(t().panel.color()); }
	public static int panelOpaque() { return fade(t().panel.color() | 0xFF000000); }
	public static int header() { return fade(t().header.color()); }
	public static int rowHover() { return fade(0x30FFFFFF); }
	public static int text() { return fade(t().text.color()); }
	public static int textDim() { return fade(t().textDim.color()); }
	public static int enabledText() { return fade(t().enabledText.color()); }
	public static int enabledRow() { return fade(t().enabledRow.color()); }
	public static int border() { return fade(t().border.color()); }
	public static int widget() { return fade(t().widget.color()); }
	public static int dim() { return fade(t().dim.color()); }

	public static int fade(int argb) {
		int a = (int) (((argb >>> 24) & 255) * alpha);
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
