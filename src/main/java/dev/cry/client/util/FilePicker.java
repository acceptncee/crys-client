package dev.cry.client.util;

import dev.cry.client.CryClient;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

/** Native "open file" dialog (SDL3). The result is handed back on the main thread. */
public final class FilePicker {
	private static SDL_DialogFileCallback callback;
	private static SDL_DialogFileFilter.Buffer imageFilter;
	private static volatile String picked;
	private static Consumer<Path> handler;

	private FilePicker() {}

	public static boolean pickImage(Consumer<Path> onPicked) {
		try {
			if (imageFilter == null) {
				imageFilter = SDL_DialogFileFilter.calloc(1);
				imageFilter.get(0).name(MemoryUtil.memUTF8("Images")).pattern(MemoryUtil.memUTF8("png;jpg;jpeg"));
			}
			if (callback != null) callback.free();
			handler = onPicked;
			callback = SDL_DialogFileCallback.create((userdata, filelist, filter) -> {
				if (filelist == 0) return;
				long first = MemoryUtil.memGetAddress(filelist);
				if (first == 0) return;
				picked = MemoryUtil.memUTF8(first);
			});
			SDLDialog.SDL_ShowOpenFileDialog(callback, 0L, Minecraft.getInstance().getWindow().handle(), imageFilter, (CharSequence) null, false);
			return true;
		} catch (Throwable t) {
			CryClient.LOGGER.warn("File dialog failed", t);
			return false;
		}
	}

	/** Call every tick/frame. */
	public static void poll() {
		String p = picked;
		if (p == null || handler == null) return;
		picked = null;
		Consumer<Path> h = handler;
		handler = null;
		h.accept(Path.of(p));
	}
}
