package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class FpsHud extends HudModule {
	public FpsHud() { super("FPS", "Shows your frames per second", 0.005f, 0.005f); leftStack = true; setEnabled(true); }
	@Override public void draw(GuiGraphicsExtractor g, boolean editing) { line(g, "FPS: ", String.valueOf(mc.getFps())); }
}
