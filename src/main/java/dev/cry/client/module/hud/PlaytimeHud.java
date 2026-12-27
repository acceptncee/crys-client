package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class PlaytimeHud extends HudModule {
	public static long sessionStart = System.currentTimeMillis();
	public PlaytimeHud() { super("Playtime", "How long you've been in this world/server", 0.005f, 0.245f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		long s = (System.currentTimeMillis() - sessionStart) / 1000;
		String t = s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
		line(g, "Playtime: ", t);
	}
}
