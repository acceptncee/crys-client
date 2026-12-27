package dev.cry.client.screenshot;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.CryClient;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import org.lwjgl.PointerBuffer;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback;
import org.lwjgl.sdl.SDL_ClipboardDataCallback;
import org.lwjgl.system.MemoryUtil;

/** Puts an image on the system clipboard (PNG for Discord/browsers, BMP for Paint & older apps). */
public final class ImageClipboard {
	private static ByteBuffer png, bmp;
	private static SDL_ClipboardDataCallback dataCb;
	private static SDL_ClipboardCleanupCallback cleanupCb;
	private static PointerBuffer mimes;

	private ImageClipboard() {}

	public static boolean copyFile(Path pngFile) {
		try {
			byte[] bytes = Files.readAllBytes(pngFile);
			try (NativeImage img = NativeImage.read(bytes)) { return copy(bytes, img); }
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't copy screenshot", e);
			return false;
		}
	}

	/** @param pngBytes the image as PNG; img the same image (used to build a BMP copy). */
	public static synchronized boolean copy(byte[] pngBytes, NativeImage img) {
		try {
			ByteBuffer newPng = MemoryUtil.memAlloc(pngBytes.length).put(pngBytes).flip();
			ByteBuffer newBmp = toBmp(img);
			freeData();
			png = newPng;
			bmp = newBmp;
			if (dataCb == null) {
				dataCb = SDL_ClipboardDataCallback.create((userdata, mimeType, sizePtr) -> {
					String mime = MemoryUtil.memUTF8(mimeType);
					ByteBuffer data = "image/bmp".equals(mime) ? bmp : png;
					if (data == null) { MemoryUtil.memPutAddress(sizePtr, 0); return 0L; }
					MemoryUtil.memPutAddress(sizePtr, data.remaining());
					return MemoryUtil.memAddress(data);
				});
				cleanupCb = SDL_ClipboardCleanupCallback.create(userdata -> {});
				mimes = MemoryUtil.memAllocPointer(2);
				mimes.put(0, MemoryUtil.memUTF8("image/png"));
				mimes.put(1, MemoryUtil.memUTF8("image/bmp"));
			}
			return SDLClipboard.SDL_SetClipboardData(dataCb, cleanupCb, 0L, mimes);
		} catch (Throwable t) {
			CryClient.LOGGER.warn("Clipboard copy failed", t);
			return false;
		}
	}

	private static void freeData() {
		// keep the old buffers alive one more copy (the OS may still be reading them)
		if (oldPng != null) MemoryUtil.memFree(oldPng);
		if (oldBmp != null) MemoryUtil.memFree(oldBmp);
		oldPng = png; oldBmp = bmp;
	}

	private static ByteBuffer oldPng, oldBmp;

	/** 32-bit BMP (BITMAPFILEHEADER + BITMAPINFOHEADER), bottom-up. */
	private static ByteBuffer toBmp(NativeImage img) {
		int w = img.getWidth(), h = img.getHeight();
		int dataSize = w * h * 4;
		ByteBuffer b = MemoryUtil.memAlloc(14 + 40 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
		b.put((byte) 'B').put((byte) 'M').putInt(14 + 40 + dataSize).putInt(0).putInt(54);
		b.putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 32).putInt(0).putInt(dataSize)
			.putInt(2835).putInt(2835).putInt(0).putInt(0);
		for (int y = h - 1; y >= 0; y--) {
			for (int x = 0; x < w; x++) {
				int argb = img.getPixel(x, y);
				b.put((byte) (argb & 255)).put((byte) ((argb >> 8) & 255)).put((byte) ((argb >> 16) & 255)).put((byte) 255);
			}
		}
		return b.flip();
	}
}
