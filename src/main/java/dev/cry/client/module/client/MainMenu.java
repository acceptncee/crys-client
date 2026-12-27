package dev.cry.client.module.client;

import com.mojang.blaze3d.Blaze3D;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import dev.cry.client.util.FilePicker;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public class MainMenu extends Module {
	public final ModeSetting background = add(new ModeSetting("Scene", "What's behind the menu", "Hands", "Hands", "Panorama", "Gradient", "Image"));
	public final NumberSetting motion = add(new NumberSetting("Motion", "How much the scene follows your mouse (%)", 100, 0, 200, 10)).visibleWhen(() -> background.is("Hands"));
	public final ModeSetting rightHand = add(new ModeSetting("Right hand", "What the right hand is made of, here and in the 3D intro", "Skin", "Skin", "Orbs")).visibleWhen(() -> background.is("Hands"));
	public final NumberSetting lively = add(new NumberSetting("Background effects", "Strength of the moving clouds, waves, rays and shooting stars, also in the 3D intro (%)", 100, 0, 150, 10)).visibleWhen(() -> background.is("Hands"));
	public final TextSetting image = add(new TextSetting("Image file", "File in the menu backgrounds folder", "", 128)).visibleWhen(() -> background.is("Image"));
	public final BoolSetting blur = add(new BoolSetting("Blur background", "Soft blur behind the buttons", false));
	public final BoolSetting fpsTip = add(new BoolSetting("FPS tip", "Show the 'get Sodium' tip when it's not installed", true));
	public final BoolSetting vanilla = add(new BoolSetting("Use vanilla menu", "Show Minecraft's normal title screen instead (flip it with the switch on either menu)", false));
	public final BoolSetting animated = add(new BoolSetting("Animations", "Smooth hover and slide-in", true));

	public MainMenu() {
		super("Main Menu", "Cry Client's own title screen. Turn off to get the vanilla one back.", Category.CLIENT);
		setEnabled(true);
		add(new ActionSetting("Browse for image...", "Pick a background picture from your PC", () -> FilePicker.pickImage(p -> {
			try {
				Path dst = dir().resolve(p.getFileName().toString());
				if (!p.toAbsolutePath().equals(dst.toAbsolutePath())) Files.copy(p, dst, StandardCopyOption.REPLACE_EXISTING);
				image.set(dst.getFileName().toString());
				background.set("Image");
			} catch (Exception e) { dev.cry.client.CryClient.LOGGER.warn("Couldn't copy menu image", e); }
		}))).visibleWhen(() -> background.is("Image"));
		add(new ActionSetting("Open backgrounds folder", "Drop .png/.jpg files here", () -> Blaze3D.openPath(dir()))).visibleWhen(() -> background.is("Image"));
	}

	/** Older versions called this setting "Background": keep a custom image if one was picked. */
	@Override
	public void load(com.google.gson.JsonObject o) {
		super.load(o);
		if (!o.has("settings")) return;
		var st = o.getAsJsonObject("settings");
		if (!st.has("Scene") && st.has("Background") && st.get("Background").getAsString().equals("Image")) background.set("Image");
	}

	public static Path dir() {
		Path d = FabricLoader.getInstance().getConfigDir().resolve("cryclient").resolve("menu");
		try { Files.createDirectories(d); } catch (Exception ignored) {}
		return d;
	}
}
