package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;
import dev.cry.client.setting.NumberSetting;

public class LowShield extends Module {
	public final NumberSetting height = add(new NumberSetting("Lower by", "How far down the shield sits", 0.15, 0.0, 0.6, 0.01));
	public final NumberSetting blockingHeight = add(new NumberSetting("Lower while blocking", "How far down it sits while you block", 0.1, 0.0, 0.6, 0.01));
	public final BoolSetting smaller = add(new BoolSetting("Smaller", "Also shrink the shield a bit", false));
	public LowShield() { super("Low Shield", "Lowers your shield in first person so you can see", Category.RENDER); }
}
