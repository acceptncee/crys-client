package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.NumberSetting;

public class Fullbright extends Module {
	public final NumberSetting strength = add(new NumberSetting("Strength", "100% = like having Night Vision", 100, 10, 100, 5));
	public Fullbright() { super("Fullbright", "See everything clearly, no torches needed", Category.RENDER); }
}
