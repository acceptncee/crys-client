package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;

public class TabPing extends Module {
	public final BoolSetting colored = add(new BoolSetting("Colored", "Green = good, red = laggy", true));
	public TabPing() { super("Tab Ping", "Show ping as a number in the player list (Tab)", Category.QOL); }
}
