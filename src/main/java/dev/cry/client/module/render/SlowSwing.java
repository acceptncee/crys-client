package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class SlowSwing extends Module {
	public final NumberSetting slowness = add(new NumberSetting("Slowness", "How much slower your arm swings", 2.0, 1.0, 6.0, 0.25));
	public final BoolSetting othersToo = add(new BoolSetting("Other players", "Also slow down other players' swings", false));
	public SlowSwing() { super("Slow Swing", "Slower, smoother arm swing animation", Category.RENDER); }
}
