package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class LowHealth extends Module {
	public final NumberSetting hearts = add(new NumberSetting("Below hearts", "Warn when you have this many hearts or fewer", 4, 1, 10, 0.5));
	public final ColorSetting color = add(new ColorSetting("Color", "Glow color", 0xA0FF2020));
	public final BoolSetting pulse = add(new BoolSetting("Pulse", "Pulse with your heartbeat", true));
	public LowHealth() { super("Low Health Warning", "Red glow around the screen when you're low", Category.RENDER); }
}
