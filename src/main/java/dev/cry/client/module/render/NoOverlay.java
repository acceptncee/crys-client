package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;

public class NoOverlay extends Module {
	public final BoolSetting pumpkin = add(new BoolSetting("Pumpkin", "Hide the carved pumpkin overlay", true));
	public final BoolSetting powderSnow = add(new BoolSetting("Powder snow", "Hide the frozen overlay", true));
	public NoOverlay() { super("No Overlay", "Removes annoying screen overlays", Category.RENDER); }
}
