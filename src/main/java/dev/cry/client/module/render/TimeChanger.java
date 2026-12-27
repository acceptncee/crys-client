package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class TimeChanger extends Module {
	public final ModeSetting preset = add(new ModeSetting("Time", "Pick a time, or Custom to use the slider", "Sunset", "Sunrise", "Day", "Noon", "Sunset", "Night", "Midnight", "Custom"));
	public final NumberSetting custom = add(new NumberSetting("Custom time", "0 = sunrise, 6000 = noon, 12000 = sunset, 18000 = midnight", 13000, 0, 23999, 100)).visibleWhen(() -> preset.is("Custom"));
	public final BoolSetting cycle = add(new BoolSetting("Moving", "Let time keep moving from the time you picked", false));

	private long offset = Long.MIN_VALUE;

	public TimeChanger() { super("Time Changer", "Change the time of day, only on your screen", Category.RENDER); }

	public long target() {
		return switch (preset.get()) {
			case "Sunrise" -> 23500;
			case "Day" -> 1000;
			case "Noon" -> 6000;
			case "Sunset" -> 12300;
			case "Night" -> 14000;
			case "Midnight" -> 18000;
			default -> custom.getInt();
		};
	}

	/** Map the real clock value to the one we show. */
	public long map(long real) {
		long day = Math.floorDiv(real, 24000L) * 24000L;
		if (!cycle.get()) { offset = Long.MIN_VALUE; return day + target(); }
		if (offset == Long.MIN_VALUE) offset = target() - Math.floorMod(real, 24000L);
		return real + offset;
	}

	@Override protected void onDisable() { offset = Long.MIN_VALUE; }
}
