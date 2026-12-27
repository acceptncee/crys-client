package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/** Adds a Reconnect button (and optional countdown) to the disconnect screen. */
public class AutoReconnect extends Module {
	public final BoolSetting auto = add(new BoolSetting("Reconnect automatically", "Count down and rejoin by itself", false));
	public final NumberSetting delay = add(new NumberSetting("Delay", "Seconds before rejoining", 5, 1, 60, 1)).visibleWhen(auto::get);
	public final NumberSetting attempts = add(new NumberSetting("Max tries", "Stop after this many automatic tries in a row", 5, 1, 20, 1)).visibleWhen(auto::get);

	public static ServerData lastServer;
	public static int triesInRow = 0;

	public AutoReconnect() { super("Auto Reconnect", "Reconnect button on the disconnect screen, with optional auto-rejoin", Category.QOL); setEnabled(true); }

	public static void reconnect() {
		if (lastServer == null) return;
		Screen parent = new JoinMultiplayerScreen(new TitleScreen());
		ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(lastServer.ip), lastServer, false, null);
	}
}
