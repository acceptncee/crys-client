package dev.cry.client.module.performance;

import com.mojang.blaze3d.Blaze3D;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.ActionSetting;
import java.net.URI;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

/** A row in the Performance column for one FPS mod: what it does + a button to its own settings screen. */
public class ModEntry extends Module {
	public final String modId;
	public final boolean installed;

	public ModEntry(String name, String modId, String what, String search) {
		super(name, describe(modId, what), Category.PERFORMANCE);
		this.modId = modId;
		this.installed = FabricLoader.getInstance().isModLoaded(modId);
		toggleable = false;
		if (installed) {
			add(new ActionSetting("Open " + name + " settings", "This mod's full settings screen", this::openSettings));
		} else {
			add(new ActionSetting("Find " + name, "Opens its page in your browser. Put the file in your mods folder next to this one.", () -> Blaze3D.openUri(URI.create(url(search)))));
		}
	}

	/** True if the other mods ship inside our jar (the normal build), false for the CurseForge build. */
	public static boolean bundledBuild() {
		return FabricLoader.getInstance().getModContainer("cryclient").map(c -> !c.getContainedMods().isEmpty()).orElse(false);
	}

	public static String url(String search) {
		return bundledBuild() ? "https://modrinth.com/mod/" + search : "https://www.curseforge.com/minecraft/search?class=mc-mods&search=" + search;
	}

	private static String describe(String modId, String what) {
		var c = FabricLoader.getInstance().getModContainer(modId);
		String status = c.isEmpty() ? "[Not installed] " : c.get().getContainingMod().isPresent() ? "[Built in, active] " : "[Installed, active] ";
		return status + what + (c.isEmpty() ? " Made by someone else; it's a free separate download." : "");
	}

	@Override
	public boolean isEnabled() { return installed; }

	private void openSettings() {
		try {
			if (FabricLoader.getInstance().isModLoaded("modmenu")) {
				var screen = dev.cry.client.util.ModMenuCompat.config(modId, mc.gui.screen());
				if (screen != null) { mc.gui.setScreen(screen); return; }
			}
		} catch (Throwable t) {
			dev.cry.client.CryClient.LOGGER.warn("Couldn't open settings for {}", modId, t);
		}
		toast(name + " has no settings screen. It works automatically.");
	}

	private void toast(String s) {
		if (mc.player != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7b[Cry] \u00a7f" + s));
		else mc.gui.hud.setOverlayMessage(Component.literal(s), false);
	}
}
