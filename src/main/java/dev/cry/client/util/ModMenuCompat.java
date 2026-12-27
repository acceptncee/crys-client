package dev.cry.client.util;

import net.minecraft.client.gui.screens.Screen;

/** The only class that touches Mod Menu, so nothing breaks when it isn't installed. Check isModLoaded("modmenu") first. */
public final class ModMenuCompat {
	private ModMenuCompat() {}

	public static Screen list(Screen parent) { return new com.terraformersmc.modmenu.gui.ModsScreen(parent); }

	/** A mod's settings screen, or null if it has none. */
	public static Screen config(String modId, Screen parent) {
		return com.terraformersmc.modmenu.ModMenu.hasConfigScreen(modId) ? com.terraformersmc.modmenu.ModMenu.getConfigScreen(modId, parent) : null;
	}
}
