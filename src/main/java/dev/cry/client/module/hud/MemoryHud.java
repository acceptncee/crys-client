package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class MemoryHud extends HudModule {
	public MemoryHud() { super("Memory", "How much RAM Minecraft is using", 0.005f, 0.3f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		Runtime r = Runtime.getRuntime();
		long used = (r.totalMemory() - r.freeMemory()) / 1048576, max = r.maxMemory() / 1048576;
		line(g, "RAM: ", used + "/" + max + " MB (" + (used * 100 / Math.max(1, max)) + "%)");
	}
}
