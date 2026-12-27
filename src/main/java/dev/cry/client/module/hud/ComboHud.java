package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ComboHud extends HudModule {
	public static int combo = 0;
	public static long lastHit = 0;
	public ComboHud() { super("Combo", "Hits in a row without getting hit back", 0.005f, 0.3f); leftStack = true; }

	@Override
	public void onTick() {
		if (mc.player != null && mc.player.hurtTime == 9) combo = 0; // got hit
		if (System.currentTimeMillis() - lastHit > 3000) combo = 0;
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		line(g, "Combo: ", String.valueOf(editing && combo == 0 ? 3 : combo));
	}
}
