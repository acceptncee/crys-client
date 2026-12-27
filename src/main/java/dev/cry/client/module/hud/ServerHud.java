package dev.cry.client.module.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ServerHud extends HudModule {
	public ServerHud() { super("Server IP", "The server you're on", 0.005f, 0.205f); leftStack = true; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		String s = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : (mc.hasSingleplayerServer() ? "Singleplayer" : "Main menu");
		line(g, "Server: ", s);
	}
}
