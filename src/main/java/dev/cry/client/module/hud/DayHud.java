package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DayHud extends HudModule {
	public DayHud() { super("Day Counter", "Which in-game day it is", 0.005f, 0.3f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		long t = mc.level == null ? 0 : mc.level.getOverworldClockTime();
		line(g, "Day: ", String.valueOf(t / 24000L + 1));
	}
}
