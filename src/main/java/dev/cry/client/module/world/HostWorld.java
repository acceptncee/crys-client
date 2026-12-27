package dev.cry.client.module.world;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.ActionSetting;
import dev.cry.client.setting.BoolSetting;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.HttpUtil;

/** One-click world hosting. Opening to LAN is picked up by the e4mc mod, which gives a public address. */
public class HostWorld extends Module {
	public final BoolSetting cheats = add(new BoolSetting("Friends can use commands", "Let people who join use cheats/commands", false));

	public HostWorld() {
		super("Host World", "Let friends anywhere join your singleplayer world. Start hosting, then send them the address that shows up in chat.", Category.WORLD);
		toggleable = false;
		add(new ActionSetting("Start hosting", "Open this world to friends (address appears in chat, click it to copy)", this::start));
		add(new ActionSetting("Stop hosting", "Close the world to other players", this::stop));
		add(new ActionSetting("Vanilla world options", "Open Minecraft's own World Options / LAN screen", this::vanilla));
	}

	private IntegratedServer server() {
		if (mc.level == null || !mc.hasSingleplayerServer()) { msg("Join a singleplayer world first."); return null; }
		return mc.getSingleplayerServer();
	}

	private void start() {
		IntegratedServer s = server();
		if (s == null) return;
		if (s.isPublished()) { msg("Already hosting. Your address is in chat (scroll up)."); return; }
		int port = HttpUtil.getAvailablePort();
		if (s.publishServer(MinecraftServer.MultiplayerScope.LAN, cheats.get(), port)) {
			if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("e4mc")) {
				msg("Open on your Wi-Fi only (port " + port + "). To let friends anywhere join, also install the free mod \"e4mc\".");
				return;
			}
			msg("Hosting started! Getting your public address... (it'll show up in chat in a few seconds)");
		} else {
			msg("Couldn't start hosting.");
		}
	}

	private void stop() {
		IntegratedServer s = server();
		if (s == null) return;
		if (s.unpublishServer()) msg("Stopped hosting."); else msg("You weren't hosting.");
	}

	private void vanilla() {
		if (server() == null) return;
		mc.gui.setScreen(new WorldOptionsScreen(mc.gui.screen(), mc.level));
	}

	private void msg(String s) {
		mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7b[Cry] \u00a7f" + s));
	}
}
