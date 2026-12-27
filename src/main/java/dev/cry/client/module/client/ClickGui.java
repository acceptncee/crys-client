package dev.cry.client.module.client;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class ClickGui extends Module {
	public final BoolSetting blur = add(new BoolSetting("Blur", "Blur the game behind the menu", true));
	public final BoolSetting descriptions = add(new BoolSetting("Tooltips", "Show descriptions on hover", true));
	public final BoolSetting animations = add(new BoolSetting("Animations", "Animate menus when they open", true));
	public final ModeSetting intro = add(new ModeSetting("3D intro", "The 3 second 3D scene when you open this menu with its key. Press any key or click to skip it.", "Every time", "Every time", "Once per session", "Off"));
	public final BoolSetting introSound = add(new BoolSetting("Intro sound", "Play sounds during the 3D intro", true)).visibleWhen(() -> !intro.is("Off"));
	public final NumberSetting ghostHands = add(new NumberSetting("Circling hands", "Two faint orb hands that slowly circle the tear behind this menu (%). 0 turns them off.", 30, 0, 100, 5));
	public final ModeSetting openAnim = add(new ModeSetting("Open animation", "How menus appear", "Pop", "Fade", "Slide", "Zoom", "Pop", "Drop")).visibleWhen(animations::get);
	public final NumberSetting animSpeed = add(new NumberSetting("Animation time", "How long the open animation takes (ms)", 260, 80, 800, 20)).visibleWhen(animations::get);

	public final ModeSetting size = add(new ModeSetting("Menu size", "Auto shrinks the menu when your GUI scale is too big for it. Reopen the menu after changing this.", "Auto", "Auto", "Match game", "Smaller"));

	public ClickGui() {
		super("Click GUI", "The menu itself. Open/close with Delete (change it in Controls). Colors and fonts are in Theme.", Category.CLIENT);
		toggleable = false;
	}
}
