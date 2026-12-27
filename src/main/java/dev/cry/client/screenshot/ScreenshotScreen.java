package dev.cry.client.screenshot;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.cry.client.CryClient;
import dev.cry.client.gui.Theme;
import dev.cry.client.module.qol.Screenshots;
import dev.cry.client.util.Txt;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/** Grid of screenshots + a viewer with copy, crop, save and delete. */
public class ScreenshotScreen extends Screen {
	private static final int THUMB_W = 120, THUMB_H = 68, GAP = 8;
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, h:mm a").withZone(ZoneId.systemDefault());

	private final @Nullable Screen parent;
	private final List<Path> files = new ArrayList<>();
	private final Map<Path, Thumb> thumbs = new HashMap<>();
	private final Set<Path> loading = new HashSet<>();
	private final Queue<Object[]> ready = new ConcurrentLinkedQueue<>();
	private int scroll = 0;
	private int counter = 0;

	// viewer
	private int viewing = -1;
	private @Nullable Identifier fullId;
	private @Nullable DynamicTexture fullTex;
	private int fullW, fullH;
	private int imgX, imgY, imgW, imgH;
	private boolean cropping = false;
	private int cropX0 = -1, cropY0, cropX1, cropY1; // image pixels
	private boolean dragging = false;
	private boolean confirmDelete = false;
	private String status = "";
	private long statusUntil = 0;

	private final List<Hit> hits = new ArrayList<>();
	private record Hit(int x0, int y0, int x1, int y1, Runnable r) {}
	private record Thumb(Identifier id, DynamicTexture tex, int w, int h) {}

	public ScreenshotScreen(@Nullable Screen parent) {
		super(Component.literal("Screenshots"));
		this.parent = parent;
		refresh();
	}

	private void refresh() {
		files.clear();
		try (Stream<Path> s = Files.list(Screenshots.dir())) {
			s.filter(p -> p.toString().toLowerCase(Locale.ROOT).endsWith(".png"))
				.sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
				.forEach(files::add);
		} catch (Exception ignored) {}
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void onClose() {
		if (viewing >= 0) { closeViewer(); return; }
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void removed() {
		for (Thumb t : thumbs.values()) minecraft.getTextureManager().release(t.id);
		thumbs.clear();
		closeViewer();
		super.removed();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		extractBlurredBackground(g);
		g.fill(0, 0, width, height, 0xC0080810);
	}

	// ---------------------------------------------------------------- thumbnails (decoded off-thread)

	private void requestThumb(Path p) {
		if (thumbs.containsKey(p) || loading.contains(p) || loading.size() > 4) return;
		loading.add(p);
		Util.backgroundExecutor().execute(() -> {
			try {
				byte[] bytes = Files.readAllBytes(p);
				try (NativeImage full = NativeImage.read(bytes)) {
					int tw = THUMB_W * 2, th = Math.max(1, full.getHeight() * tw / full.getWidth());
					NativeImage small = new NativeImage(tw, th, false);
					full.resizeSubRectTo(0, 0, full.getWidth(), full.getHeight(), small);
					ready.add(new Object[] { p, small });
				}
			} catch (Exception e) {
				ready.add(new Object[] { p, null });
			}
		});
	}

	private void uploadReady() {
		Object[] r;
		int n = 0;
		while (n++ < 3 && (r = ready.poll()) != null) {
			Path p = (Path) r[0];
			loading.remove(p);
			NativeImage img = (NativeImage) r[1];
			if (img == null) continue;
			Identifier id = Identifier.fromNamespaceAndPath("cryclient", "shot_thumb_" + (counter++));
			DynamicTexture tex = new DynamicTexture(() -> "cryclient thumb", img);
			minecraft.getTextureManager().register(id, tex);
			thumbs.put(p, new Thumb(id, tex, img.getWidth(), img.getHeight()));
		}
	}

	// ---------------------------------------------------------------- render

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		hits.clear();
		uploadReady();
		if (viewing >= 0) renderViewer(g, mx, my);
		else renderGrid(g, mx, my);
		if (!status.isEmpty() && System.currentTimeMillis() < statusUntil) {
			int w = Txt.mw(status) + 16;
			dev.cry.client.gui.Ui.card(g, (width - w) / 2, height - 46, w, 17, 8, 0xF0161226);
			dev.cry.client.gui.Ui.ring(g, (width - w) / 2, height - 46, w, 17, 8, Theme.accent());
			Txt.menu(g, status, (width - w) / 2 + 9, height - 42, 0xFFFFFFFF, false);
		}
	}

	private void renderGrid(GuiGraphicsExtractor g, int mx, int my) {
		Txt.menu(g, "Screenshots", 14, 10, Theme.accent(), false);
		Txt.menu(g, files.size() + " total  \u2022  click one to view, copy or crop", 14 + Txt.mw("Screenshots") + 8, 10, Theme.textDim(), false);
		int bx = width - 14;
		bx -= button(g, "Close", bx, 6, mx, my, this::onClose, true) + 4;
		bx -= button(g, "Open folder", bx, 6, mx, my, () -> Blaze3D.openPath(Screenshots.dir()), true) + 4;
		button(g, "Refresh", bx, 6, mx, my, this::refresh, true);

		if (files.isEmpty()) {
			String s = "No screenshots yet. Press F2 in game to take one.";
			Txt.menu(g, s, (width - Txt.mw(s)) / 2, height / 2, Theme.textDim(), false);
			return;
		}
		int top = 30, cols = Math.max(1, (width - 20 + GAP) / (THUMB_W + GAP));
		int gridW = cols * (THUMB_W + GAP) - GAP, left = (width - gridW) / 2;
		int rowH = THUMB_H + 22;
		int rows = (files.size() + cols - 1) / cols;
		int maxScroll = Math.max(0, rows * rowH - (height - top - 8));
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		g.enableScissor(0, top, width, height);
		for (int i = 0; i < files.size(); i++) {
			int x = left + (i % cols) * (THUMB_W + GAP), y = top + (i / cols) * rowH - scroll;
			if (y + rowH < top || y > height) continue;
			Path p = files.get(i);
			boolean hov = mx >= x && mx < x + THUMB_W && my >= y && my < y + THUMB_H && my >= top;
			float hk = dev.cry.client.gui.Ui.hover("shot" + x + "_" + y, hov);
			if (hk > 0.01f) dev.cry.client.gui.Ui.glow(g, x + 4, y + 4, THUMB_W - 8, THUMB_H - 8, 24, dev.cry.client.util.ColorUtil.withAlpha(Theme.accentRaw(), Math.round(170 * hk)));
			dev.cry.client.gui.Ui.round(g, x - 2, y - 2, THUMB_W + 4, THUMB_H + 4, 3, dev.cry.client.gui.Ui.mix(0xFF2A2636, Theme.accent(), hk));
			Thumb t = thumbs.get(p);
			if (t == null) {
				requestThumb(p);
				g.fill(x, y, x + THUMB_W, y + THUMB_H, 0xFF16161E);
				Txt.menu(g, "...", x + THUMB_W / 2 - 6, y + THUMB_H / 2 - 4, Theme.textDim(), false);
			} else {
				drawFit(g, t.id, t.w, t.h, x, y, THUMB_W, THUMB_H, true);
			}
			String date = DATE.format(Instant.ofEpochMilli(p.toFile().lastModified()));
			Txt.menu(g, date, x, y + THUMB_H + 4, hov ? Theme.text() : Theme.textDim(), false);
			final int idx = i;
			if (my >= top) hits.add(new Hit(x, Math.max(y, top), x + THUMB_W, y + THUMB_H, () -> openViewer(idx)));
		}
		g.disableScissor();
	}

	/** Draws an image scaled to fit (or cover) a box. */
	private void drawFit(GuiGraphicsExtractor g, Identifier id, int tw, int th, int x, int y, int w, int h, boolean cover) {
		float br = (float) w / h, ir = (float) tw / th;
		if (cover) {
			int sw = tw, sh = th, u = 0, v = 0;
			if (ir > br) { sw = Math.round(th * br); u = (tw - sw) / 2; } else { sh = Math.round(tw / br); v = (th - sh) / 2; }
			g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, sw, sh, tw, th);
		} else {
			int dw = w, dh = h;
			if (ir > br) dh = Math.round(w / ir); else dw = Math.round(h * ir);
			imgX = x + (w - dw) / 2; imgY = y + (h - dh) / 2; imgW = dw; imgH = dh;
			g.blit(RenderPipelines.GUI_TEXTURED, id, imgX, imgY, 0, 0, dw, dh, tw, th, tw, th);
		}
	}

	private void renderViewer(GuiGraphicsExtractor g, int mx, int my) {
		Path p = files.get(viewing);
		if (fullTex == null) loadFull(p);
		int top = 30, bottom = height - 54;
		if (fullTex != null) {
			drawFit(g, fullId, fullW, fullH, 14, top, width - 28, bottom - top, false);
			if (cropping && cropX0 >= 0) {
				int[] r = cropRectScreen();
				// darken outside the crop
				g.fill(imgX, imgY, imgX + imgW, r[1], 0xA0000000);
				g.fill(imgX, r[3], imgX + imgW, imgY + imgH, 0xA0000000);
				g.fill(imgX, r[1], r[0], r[3], 0xA0000000);
				g.fill(r[2], r[1], imgX + imgW, r[3], 0xA0000000);
				g.outline(r[0], r[1], r[2] - r[0], r[3] - r[1], Theme.accent());
				int[] c = cropRectImage();
				String size = (c[2] - c[0]) + " x " + (c[3] - c[1]);
				Txt.menu(g, size, r[0] + 3, r[1] + 3, 0xFFFFFFFF, false);
			}
		}
		String name = p.getFileName().toString();
		Txt.menu(g, name, 14, 10, Theme.text(), false);
		Txt.menu(g, (viewing + 1) + " / " + files.size() + "  \u2022  " + fullW + " x " + fullH, 14 + Txt.mw(name) + 8, 10, Theme.textDim(), false);
		button(g, "Back", width - 14, 6, mx, my, this::closeViewer, true);

		// toolbar
		int y = height - 44;
		List<Object[]> tools = new ArrayList<>();
		if (cropping) {
			Txt.menu(g, cropX0 < 0 ? "Drag on the picture to pick an area" : "Drag again to redo", 14, y - 12, Theme.textDim(), false);
			tools.add(new Object[] { "Copy crop", (Runnable) () -> copyCrop() });
			tools.add(new Object[] { "Save crop", (Runnable) () -> saveCrop() });
			tools.add(new Object[] { "Cancel", (Runnable) () -> { cropping = false; cropX0 = -1; } });
		} else {
			tools.add(new Object[] { "<", (Runnable) () -> step(-1) });
			tools.add(new Object[] { "Copy", (Runnable) () -> say(ImageClipboard.copyFile(p) ? "Copied to clipboard!" : "Couldn't copy") });
			tools.add(new Object[] { "Crop", (Runnable) () -> { cropping = true; cropX0 = -1; } });
			tools.add(new Object[] { "Open folder", (Runnable) () -> Blaze3D.openPath(Screenshots.dir()) });
			tools.add(new Object[] { confirmDelete ? "Click again to delete" : "Delete", (Runnable) this::delete });
			tools.add(new Object[] { ">", (Runnable) () -> step(1) });
		}
		int total = 0;
		for (Object[] t : tools) total += Txt.mw((String) t[0]) + 14 + 6;
		int x = (width - total) / 2;
		for (Object[] t : tools) x += button(g, (String) t[0], x, y, mx, my, (Runnable) t[1], false) + 6;
	}

	/** @return width */
	private int button(GuiGraphicsExtractor g, String label, int x, int y, int mx, int my, Runnable r, boolean rightAligned) {
		int w = Txt.mw(label) + 14, h = 18;
		if (rightAligned) x -= w;
		boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
		boolean danger = label.startsWith("Click again");
		dev.cry.client.gui.Ui.round(g, x, y, w, h, 5, danger ? 0xFFB03040 : hov ? Theme.accent() : 0xE0231F33);
		dev.cry.client.gui.Ui.ring(g, x, y, w, h, 5, 0x30FFFFFF);
		Txt.menu(g, label, x + 7, y + 5, 0xFFFFFFFF, false);
		final int fx = x;
		hits.add(new Hit(fx, y, fx + w, y + h, r));
		return w;
	}

	// ---------------------------------------------------------------- viewer actions

	private void openViewer(int idx) { closeViewer(); viewing = idx; confirmDelete = false; }

	private void closeViewer() {
		if (fullId != null) minecraft.getTextureManager().release(fullId);
		fullId = null; fullTex = null;
		viewing = -1; cropping = false; cropX0 = -1; confirmDelete = false;
	}

	private void step(int d) {
		if (files.isEmpty()) return;
		int next = Math.floorMod(viewing + d, files.size());
		openViewer(next);
	}

	private void loadFull(Path p) {
		try {
			NativeImage img = NativeImage.read(Files.readAllBytes(p));
			fullW = img.getWidth(); fullH = img.getHeight();
			fullId = Identifier.fromNamespaceAndPath("cryclient", "shot_full_" + (counter++));
			fullTex = new DynamicTexture(() -> "cryclient screenshot", img);
			minecraft.getTextureManager().register(fullId, fullTex);
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't open screenshot {}", p, e);
			say("Couldn't open that file");
			closeViewer();
		}
	}

	private void delete() {
		if (!confirmDelete) { confirmDelete = true; return; }
		Path p = files.get(viewing);
		try {
			Files.deleteIfExists(p);
			Thumb t = thumbs.remove(p);
			if (t != null) minecraft.getTextureManager().release(t.id);
			int idx = viewing;
			closeViewer();
			refresh();
			if (!files.isEmpty()) openViewer(Math.min(idx, files.size() - 1));
			say("Deleted");
		} catch (Exception e) {
			say("Couldn't delete it");
		}
	}

	private int[] cropRectImage() {
		int x0 = Math.min(cropX0, cropX1), x1 = Math.max(cropX0, cropX1);
		int y0 = Math.min(cropY0, cropY1), y1 = Math.max(cropY0, cropY1);
		return new int[] { clamp(x0, 0, fullW), clamp(y0, 0, fullH), clamp(x1, 0, fullW), clamp(y1, 0, fullH) };
	}

	private int[] cropRectScreen() {
		int[] c = cropRectImage();
		return new int[] { imgX + c[0] * imgW / fullW, imgY + c[1] * imgH / fullH, imgX + c[2] * imgW / fullW, imgY + c[3] * imgH / fullH };
	}

	private @Nullable NativeImage cropImage() {
		if (fullTex == null || cropX0 < 0) { say("Drag on the picture first"); return null; }
		int[] c = cropRectImage();
		int w = c[2] - c[0], h = c[3] - c[1];
		if (w < 2 || h < 2) { say("That area is too small"); return null; }
		NativeImage src = fullTex.getPixels();
		NativeImage out = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.setPixel(x, y, src.getPixel(c[0] + x, c[1] + y));
		return out;
	}

	private Path cropPath() {
		String base = files.get(viewing).getFileName().toString().replaceFirst("\\.png$", "");
		Path p = Screenshots.dir().resolve(base + "_crop.png");
		int n = 2;
		while (Files.exists(p)) p = Screenshots.dir().resolve(base + "_crop" + (n++) + ".png");
		return p;
	}

	private void copyCrop() {
		try (NativeImage img = cropImage()) {
			if (img == null) return;
			Path tmp = Files.createTempFile("cryclient_crop", ".png");
			img.writeToFile(tmp);
			boolean ok = ImageClipboard.copy(Files.readAllBytes(tmp), img);
			Files.deleteIfExists(tmp);
			say(ok ? "Cropped picture copied!" : "Couldn't copy");
		} catch (Exception e) {
			say("Couldn't copy");
		}
	}

	private void saveCrop() {
		try (NativeImage img = cropImage()) {
			if (img == null) return;
			Path p = cropPath();
			img.writeToFile(p);
			say("Saved " + p.getFileName());
			refresh();
			cropping = false; cropX0 = -1;
			viewing = Math.max(0, files.indexOf(p));
			if (fullId != null) minecraft.getTextureManager().release(fullId);
			fullId = null; fullTex = null;
		} catch (Exception e) {
			say("Couldn't save");
		}
	}

	private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 2500; }

	private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

	private int toImgX(double sx) { return (int) Math.round((sx - imgX) * fullW / (double) imgW); }
	private int toImgY(double sy) { return (int) Math.round((sy - imgY) * fullH / (double) imgH); }

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		int mx = (int) e.x(), my = (int) e.y();
		if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			for (int i = hits.size() - 1; i >= 0; i--) {
				Hit h = hits.get(i);
				if (mx >= h.x0 && mx < h.x1 && my >= h.y0 && my < h.y1) {
					if (!(h.r == null)) { boolean wasDelete = confirmDelete; h.r.run(); if (wasDelete && confirmDelete) confirmDelete = false; }
					return true;
				}
			}
			confirmDelete = false;
			if (viewing >= 0 && cropping && mx >= imgX && mx < imgX + imgW && my >= imgY && my < imgY + imgH) {
				cropX0 = cropX1 = toImgX(mx);
				cropY0 = cropY1 = toImgY(my);
				dragging = true;
				return true;
			}
		}
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging) { cropX1 = toImgX(e.x()); cropY1 = toImgY(e.y()); return true; }
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		dragging = false;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (viewing >= 0) { step(sy > 0 ? -1 : 1); return true; }
		scroll -= (int) (sy * 30);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (viewing >= 0 && !cropping) {
			if (e.key() == InputConstants.KEY_LEFT) { step(-1); return true; }
			if (e.key() == InputConstants.KEY_RIGHT) { step(1); return true; }
		}
		if (e.key() == InputConstants.KEY_ESCAPE && cropping) { cropping = false; cropX0 = -1; return true; }
		return super.keyPressed(e);
	}
}
