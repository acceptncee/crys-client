package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.NumberSetting;

public class LowFire extends Module {
	public final NumberSetting height = add(new NumberSetting("Lower by", "How far down the fire overlay moves", 0.35, 0.0, 0.8, 0.05));
	public final NumberSetting size = add(new NumberSetting("Size", "Size of the fire overlay", 1.0, 0.3, 1.0, 0.05));
	public LowFire() { super("Low Fire", "Moves the on-fire overlay down so you can see", Category.RENDER); }
}
