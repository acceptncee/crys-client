package dev.cry.client.module.hud;

import dev.cry.client.setting.ModeSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ClockHud extends HudModule {
	public final ModeSetting format = add(new ModeSetting("Format", "12 or 24 hour", "12h", "12h", "24h"));
	public ClockHud() { super("Clock", "Real-life time", 0.005f, 0.165f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		String t = LocalTime.now().format(DateTimeFormatter.ofPattern(format.is("12h") ? "h:mm a" : "HH:mm"));
		line(g, "Time: ", t);
	}
}
