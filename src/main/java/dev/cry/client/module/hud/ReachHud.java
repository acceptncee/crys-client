package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ReachHud extends HudModule {
	public static double lastReach = 0;
	public static long lastHit = 0;
	public ReachHud() { super("Reach", "How far away you hit something from", 0.005f, 0.3f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		boolean recent = System.currentTimeMillis() - lastHit < 3000;
		line(g, "Reach: ", recent || editing ? String.format("%.2f", editing && !recent ? 2.87 : lastReach) : "-");
	}
}
