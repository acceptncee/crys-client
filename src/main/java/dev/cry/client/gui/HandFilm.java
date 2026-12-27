package dev.cry.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.CryClient;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The skin hand uncurling: 60 rendered pictures a second with see-through edges, laid into the live scene.
 * Background threads unpack a few pictures ahead, and one texture is refilled as it plays.
 */
public final class HandFilm {
	private static final int FPS = 60, AHEAD = 14;
	private static final Identifier TEX = Identifier.fromNamespaceAndPath("cryclient", "scene/hand_film");
	private static int[] rects;
	private static int frames, texW, texH;
	private static NativeImage image;
	private static Ui.SmoothTexture texture;
	private static HandFilm playing;

	private final ConcurrentHashMap<Integer, byte[]> ready = new ConcurrentHashMap<>();
	private final AtomicInteger next = new AtomicInteger();
	private volatile int playhead = 0;
	private volatile boolean stopped = false;
	private int shown = -1;

	private HandFilm() {}

	/** Starts unpacking from the first picture, or returns null if the files can't be read. */
	public static HandFilm start() {
		if (rects == null) {
			try (DataInputStream in = new DataInputStream(new BufferedInputStream(HandFilm.class.getResourceAsStream("/assets/cryclient/scene/film.bin")))) {
				frames = in.readInt(); texW = in.readInt(); texH = in.readInt();
				int[] r = new int[frames * 4];
				for (int i = 0; i < r.length; i++) r[i] = in.readInt();
				rects = r;
			} catch (Exception e) {
				CryClient.LOGGER.warn("Couldn't load the hand animation", e);
				return null;
			}
		}
		if (playing != null) playing.stop();
		HandFilm f = new HandFilm();
		playing = f;
		for (int i = 0; i < 2; i++) {
			Thread t = new Thread(f::decode, "Cry hand decoder " + i);
			t.setDaemon(true);
			t.start();
		}
		return f;
	}

	public void stop() { stopped = true; ready.clear(); }

	/** Tests wait on this to look at an exact picture. */
	public boolean has(float time) { int f = Math.min(frames - 1, (int) (time * FPS)); return stopped || shown >= f || ready.containsKey(f); }
	/** True once the first pictures are unpacked. */
	public boolean started() { return stopped || shown >= 0 || ready.containsKey(0) && ready.size() >= 4; }

	private void decode() {
		ImageIO.setUseCache(false);
		try {
			for (int f; !stopped && (f = next.getAndIncrement()) < frames; ) {
				while (!stopped && f > playhead + AHEAD) Thread.sleep(2);
				if (f < playhead) continue; // fell behind: skip to where we are
				int w = rects[f * 4 + 2], h = rects[f * 4 + 3];
				BufferedImage b;
				try (var in = HandFilm.class.getResourceAsStream(String.format("/assets/cryclient/scene/film/%03d.jpg", f))) { b = ImageIO.read(in); }
				if (b.getType() != BufferedImage.TYPE_3BYTE_BGR) {
					BufferedImage c = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
					c.getGraphics().drawImage(b, 0, 0, null);
					b = c;
				}
				// the top half holds the color, the bottom half how solid it is
				byte[] s = ((DataBufferByte) b.getRaster().getDataBuffer()).getData(), o = new byte[w * h * 4];
				for (int i = 0, j = 0, a = w * h * 3; j < o.length; i += 3, j += 4, a += 3) {
					int v = s[a] & 255;
					v = v < 6 ? 0 : v > 250 ? 255 : v;
					o[j] = s[i + 2]; o[j + 1] = s[i + 1]; o[j + 2] = s[i]; o[j + 3] = (byte) v;
				}
				if (!stopped) ready.put(f, o);
			}
		} catch (InterruptedException e) {
			// stopping
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't play the hand animation", e);
			stopped = true;
		}
	}

	/** lower turns the picture down around the elbow (radians). cx, cy is the middle of the view and k the size of one picture pixel. */
	void draw(GuiGraphicsExtractor g, int w, int h, float time, float cx, float cy, float k, float lower, int col) {
		int want = Math.max(0, Math.min(frames - 1, (int) (time * FPS)));
		playhead = want;
		int pick = -1;
		for (int f : ready.keySet()) if (f <= want && f > pick) pick = f;
		if (pick > shown) {
			if (image == null) {
				image = new NativeImage(texW, texH, false);
				texture = new Ui.SmoothTexture("cry hand film", image);
				Minecraft.getInstance().getTextureManager().register(TEX, texture);
			}
			byte[] px = ready.get(pick);
			int fw = rects[pick * 4 + 2], fh = rects[pick * 4 + 3];
			ByteBuffer dst = image.getPixelBytes();
			for (int y = 0; y < fh; y++) dst.put(y * texW * 4, px, y * fw * 4, fw * 4);
			texture.upload();
			shown = pick;
			final int p = pick;
			ready.keySet().removeIf(f -> f <= p);
		}
		if (shown < 0) return;
		int o = shown * 4;
		float x = cx + (rects[o] - 1280) * k, y = cy + (rects[o + 1] - 540) * k, fw = rects[o + 2], fh = rects[o + 3];
		Scene3D.Mesh m = new Scene3D.Mesh(g, RenderPipelines.GUI_TEXTURED, TEX, w, h, 1);
		float c = (float) Math.cos(lower), s = (float) Math.sin(lower), ex = cx + 1280 * k, ey = cy - 140 * k;
		for (int i = 0; i < 4; i++) {
			boolean r = i == 2 || i == 3, b = i == 1 || i == 2;
			float dx = x + (r ? fw * k : 0) - ex, dy = y + (b ? fh * k : 0) - ey;
			m.vert(ex + dx * c + dy * s, ey - dx * s + dy * c, r ? fw / texW : 0, b ? fh / texH : 0, col);
		}
		m.submit(g);
	}
}
