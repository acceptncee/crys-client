package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class SaturationHud extends HudModule {
	public SaturationHud() { super("Saturation", "Hidden food saturation (how long until you get hungry)", 0.005f, 0.3f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		float s = mc.player == null ? 5f : mc.player.getFoodData().getSaturationLevel();
		line(g, "Saturation: ", String.format("%.1f", s));
	}
}
