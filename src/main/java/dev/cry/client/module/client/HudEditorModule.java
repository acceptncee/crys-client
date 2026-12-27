package dev.cry.client.module.client;

import dev.cry.client.gui.HudEditorScreen;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class HudEditorModule extends Module {
	public final BoolSetting snap = add(new BoolSetting("Snap", "Snap HUD elements to edges and each other", true));
	public final BoolSetting grid = add(new BoolSetting("Grid", "Show a grid in the editor", false));

	public HudEditorModule() {
		super("HUD Editor", "Drag your HUD elements around", Category.CLIENT);
		toggleable = false;
		add(new ActionSetting("Open editor", "Move and resize HUD elements", () -> mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()))));
		add(new ActionSetting("Reset positions", "Put every HUD element back to default", () -> dev.cry.client.hud.HudManager.resetPositions()));
	}
}
