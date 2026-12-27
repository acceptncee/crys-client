package dev.cry.client.module.hud;

import dev.cry.client.setting.BoolSetting;
import dev.cry.client.util.ClickCounter;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class CpsHud extends HudModule {
	public final BoolSetting right = add(new BoolSetting("Right click", "Also show right-click CPS", true));
	public CpsHud() { super("CPS", "Clicks per second", 0.005f, 0.085f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		String v = right.get() ? ClickCounter.leftCps() + " | " + ClickCounter.rightCps() : String.valueOf(ClickCounter.leftCps());
		line(g, "CPS: ", v);
	}
}
