package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SpeedHud extends HudModule {
	public SpeedHud() { super("Speed", "How fast you're moving (blocks per second)", 0.005f, 0.285f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		double bps = 0;
		if (mc.player != null) {
			double dx = mc.player.getX() - mc.player.xo, dz = mc.player.getZ() - mc.player.zo;
			bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
		}
		line(g, "Speed: ", String.format("%.1f b/s", bps));
	}
}
