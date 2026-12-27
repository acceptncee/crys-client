package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.NumberSetting;

public class ClearWeather extends Module {
	public final NumberSetting rain = add(new NumberSetting("Rain / snow removed", "100% = no rain or snow at all", 100, 0, 100, 5));
	public final NumberSetting thunder = add(new NumberSetting("Storm removed", "100% = no thunderstorm darkness", 100, 0, 100, 5));
	public ClearWeather() { super("Clear Weather", "Turn down rain, snow and storms (only on your screen)", Category.RENDER); }
}
