package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class Scoreboard extends Module {
	public final BoolSetting hide = add(new BoolSetting("Hide", "Hide the sidebar completely", false));
	public final NumberSetting scale = add(new NumberSetting("Scale", "Sidebar size", 1.0, 0.5, 1.5, 0.05));
	public Scoreboard() { super("Scoreboard", "Hide or resize the sidebar scoreboard", Category.QOL); }
}
