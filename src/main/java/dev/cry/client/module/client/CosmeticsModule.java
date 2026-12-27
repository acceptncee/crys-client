package dev.cry.client.module.client;

import dev.cry.client.hub.CryHubScreen;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class CosmeticsModule extends Module {
	public final BoolSetting showCape = add(new BoolSetting("Show cape", "Show your Cry Client cape", true));
	public final BoolSetting elytra = add(new BoolSetting("Cape on elytra", "Your elytra uses your cape design too", true));
	public final BoolSetting showHat = add(new BoolSetting("Show hat", "Show your hat", true));
	public final BoolSetting autoCamera = add(new BoolSetting("Emote camera", "Switch to front view while emoting so you can see it", true));

	public CosmeticsModule() {
		super("Cosmetics & Quests", "Daily quests, Tears, and the shop for capes, hats and emotes. Press H to open, hold V for emotes.", Category.CLIENT);
		toggleable = false;
		add(new ActionSetting("Open Cry Hub", "Quests + shop", () -> mc.gui.setScreen(new CryHubScreen(mc.gui.screen()))));
	}
}
