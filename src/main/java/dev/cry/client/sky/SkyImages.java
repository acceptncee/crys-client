package dev.cry.client.sky;

import dev.cry.client.CryClient;
import dev.cry.client.module.render.SkyChanger;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

/** The skies folder + the native "Browse..." file picker. */
public final class SkyImages {
	private static volatile String picked;
	private static SDL_DialogFileCallback callback; // keep alive while the dialog is open
	private static SDL_DialogFileFilter.Buffer filters; // SDL reads these until the dialog closes

	private SkyImages() {}

	public static Path dir() {
		Path d = FabricLoader.getInstance().getConfigDir().resolve("cryclient").resolve("skies");
		try { Files.createDirectories(d); } catch (IOException ignored) {}
		return d;
	}

	public static List<String> list() {
		List<String> out = new ArrayList<>();
		try (Stream<Path> s = Files.list(dir())) {
			s.map(p -> p.getFileName().toString()).filter(SkyImages::isImage).sorted().forEach(out::add);
		} catch (IOException ignored) {}
		return out;
	}

	static boolean isImage(String n) {
		String l = n.toLowerCase(Locale.ROOT);
		return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg");
	}

	public static void next(SkyChanger s) {
		List<String> l = list();
		if (l.isEmpty()) { msg("No images in the skies folder yet. Use Browse or Open skies folder."); return; }
		int i = l.indexOf(s.image.get());
		s.image.set(l.get((i + 1) % l.size()));
		msg("Sky image: " + s.image.get());
	}

	public static void browse(SkyChanger s) {
		Minecraft mc = Minecraft.getInstance();
		try {
			if (filters == null) {
				filters = SDL_DialogFileFilter.calloc(1);
				filters.get(0).name(MemoryUtil.memUTF8("Images")).pattern(MemoryUtil.memUTF8("png;jpg;jpeg"));
			}
			if (callback != null) callback.free();
			callback = SDL_DialogFileCallback.create((userdata, filelist, filter) -> {
				if (filelist == 0) return; // error
				long first = MemoryUtil.memGetAddress(filelist);
				if (first == 0) return; // cancelled
				picked = MemoryUtil.memUTF8(first);
			});
			SDLDialog.SDL_ShowOpenFileDialog(callback, 0L, mc.getWindow().handle(), filters, (CharSequence) null, false);
		} catch (Throwable t) {
			CryClient.LOGGER.warn("File dialog failed", t);
			msg("Couldn't open the file picker. Use 'Open skies folder' and drop your image in there instead.");
		}
	}

	/** Called every tick: handles a file picked in the dialog (callback can come from another thread). */
	public static void tick(SkyChanger s) {
		String p = picked;
		if (p == null) return;
		picked = null;
		try {
			Path src = Path.of(p);
			if (!isImage(src.getFileName().toString())) { msg("That's not a .png or .jpg"); return; }
			Path dst = dir().resolve(src.getFileName().toString());
			if (!src.toAbsolutePath().equals(dst.toAbsolutePath())) Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
			s.image.set(dst.getFileName().toString());
			s.mode.set("Image");
			msg("Sky set to " + dst.getFileName());
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't copy sky image", e);
			msg("Couldn't load that image.");
		}
	}

	static void msg(String s) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui != null && mc.gui.hud != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7b[Cry] \u00a7f" + s));
	}
}
