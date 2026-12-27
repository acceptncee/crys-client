package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;

public class NoFog extends Module {
	public final BoolSetting water = add(new BoolSetting("Water", "See further underwater", true));
	public final BoolSetting lava = add(new BoolSetting("Lava", "See through lava", true));
	public final BoolSetting snow = add(new BoolSetting("Powder snow", "See inside powder snow", true));
	public final BoolSetting world = add(new BoolSetting("World", "Remove distance fog", false));
	public NoFog() { super("No Fog", "Removes fog", Category.RENDER); }
}
