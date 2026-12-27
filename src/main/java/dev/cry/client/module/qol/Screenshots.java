package dev.cry.client.module.qol;

import com.mojang.blaze3d.Blaze3D;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.screenshot.ImageClipboard;
import dev.cry.client.screenshot.ScreenshotScreen;
import dev.cry.client.setting.*;
import java.nio.file.*;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;

public class Screenshots extends Module {
	public final BoolSetting autoCopy = add(new BoolSetting("Copy after F2", "Every screenshot you take goes straight to your clipboard", true));
	public final BoolSetting message = add(new BoolSetting("Chat message", "Say in chat when it's copied", true));

	private long lastSeen = -1;
	private int timer = 0;

	public Screenshots() {
		super("Screenshots", "Screenshot manager (press K): view, crop, copy to clipboard, delete", Category.QOL);
		setEnabled(true);
		add(new ActionSetting("Open screenshot manager", "Browse your screenshots", () -> mc.gui.setScreen(new ScreenshotScreen(mc.gui.screen()))));
		add(new ActionSetting("Open screenshots folder", "Open the folder on your PC", () -> Blaze3D.openPath(dir())));
	}

	public static Path dir() {
		Path d = mc.gameDirectory.toPath().resolve("screenshots");
		try { Files.createDirectories(d); } catch (Exception ignored) {}
		return d;
	}

	public static Path newest() {
		try (Stream<Path> s = Files.list(dir())) {
			return s.filter(p -> p.toString().toLowerCase().endsWith(".png"))
				.max(java.util.Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
		} catch (Exception e) { return null; }
	}

	@Override
	public void onTick() {
		if (!autoCopy.get() || ++timer < 10) return;
		timer = 0;
		Path n = newest();
		long m = n == null ? 0 : n.toFile().lastModified();
		if (lastSeen < 0) { lastSeen = m; return; } // first check: just remember
		if (n != null && m > lastSeen && System.currentTimeMillis() - m > 300) { // file finished writing
			lastSeen = m;
			boolean ok = ImageClipboard.copyFile(n);
			if (message.get()) mc.gui.hud.getChat().addClientSystemMessage(Component.literal(ok
				? "\u00a7b[Cry] \u00a7fScreenshot copied to clipboard. Press \u00a7eK\u00a7f to crop or manage."
				: "\u00a7b[Cry] \u00a7cCouldn't copy screenshot to clipboard."));
		}
	}
}
