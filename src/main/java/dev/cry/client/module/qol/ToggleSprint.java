package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;

public class ToggleSprint extends Module {
	public ToggleSprint() { super("Toggle Sprint", "Always sprint when walking forward", Category.QOL); }

	@Override
	public void onTick() {
		if (mc.player == null) return;
		if (!mc.options.keySprint.isDown()) mc.options.keySprint.setDown(true);
	}

	@Override
	protected void onDisable() {
		mc.options.keySprint.setDown(false);
	}
}
