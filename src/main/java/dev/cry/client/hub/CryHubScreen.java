package dev.cry.client.hub;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.cosmetics.*;
import dev.cry.client.gui.Theme;
import dev.cry.client.gui.Ui;
import dev.cry.client.progress.Progress;
import dev.cry.client.quest.Quest;
import dev.cry.client.quest.QuestManager;
import dev.cry.client.quest.QuestPool;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.FilePicker;
import dev.cry.client.util.Txt;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Daily quests + the cosmetics shop, with a live preview of your player. */
public class CryHubScreen extends Screen {
	private static final String[] TABS = { "Quests", "Capes", "Hats", "Emotes" };
	private static int tab = 0;

	private final @Nullable Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private record Hit(int x0, int y0, int x1, int y1, Runnable r) {}

	private int scroll = 0;
	private @Nullable String confirmBuy = null;
	private String status = "";
	private long statusUntil = 0;
	private float spin = 200f; // preview rotation; starts showing the back so capes are visible
	private boolean draggingPreview = false;
	private int previewX0, previewX1, previewY0, previewY1;

	public CryHubScreen(@Nullable Screen parent) {
		super(Component.literal("Cry Hub"));
		this.parent = parent;
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void onClose() {
		Cosmetics.previewCape = null; Cosmetics.previewHat = null;
		Progress.save();
		minecraft.gui.setScreen(parent);
	}

	@Override
	public void removed() { Cosmetics.previewCape = null; Cosmetics.previewHat = null; super.removed(); }

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		extractBlurredBackground(g);
		g.fill(0, 0, width, height, 0xB0080810);
	}

	private boolean hasPreview() { return minecraft.player != null && width >= 330; }

	private final long openedAt = System.currentTimeMillis();

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		FilePicker.poll();
		boolean cry$pushed = dev.cry.client.gui.ScreenAnim.begin(g, openedAt, width, height);
		hits.clear();
		Cosmetics.previewCape = null; Cosmetics.previewHat = null;

		// header
		g.fillGradient(0, 0, width, 40, 0xC0060509, 0x00060509);
		int x = 10;
		Txt.menu(g, "Cry Hub", x, 8, 0xFFFFFFFF, false);
		x += Txt.mw("Cry Hub") + 14;
		for (int i = 0; i < TABS.length; i++) {
			int w = Txt.mw(TABS[i]) + 14;
			boolean sel = i == tab, hov = in(mx, my, x, 4, x + w, 20);
			float sk = Ui.ease("hubTab" + i, sel ? 1 : 0, 14), hk = Ui.hover("hubTabH" + i, hov);
			Ui.glow(g, x + 4, 8, w - 8, 8, 16, ColorUtil.withAlpha(Theme.accentRaw(), Math.round(120 * sk)));
			Ui.round(g, x, 4, w, 16, 8, Ui.mix(ColorUtil.withAlpha(0xFFFFFF, Math.round(34 * hk)), Theme.accent(), sk));
			Txt.menu(g, TABS[i], x + 7, 8, sel ? 0xFFFFFFFF : Theme.text(), false);
			final int t = i;
			hits.add(new Hit(x, 4, x + w, 20, () -> { tab = t; scroll = 0; confirmBuy = null; }));
			x += w + 3;
		}
		String bal = String.valueOf(Progress.get().tears);
		int bw = Txt.mw(bal);
		Ui.round(g, width - bw - 34, 4, bw + 26, 16, 8, 0x90142232);
		Ui.ring(g, width - bw - 34, 4, bw + 26, 16, 8, 0x506FC8FF);
		Notifications.drawTear(g, width - bw - 28, 6, 0xFF6FC8FF);
		Txt.menu(g, bal, width - bw - 16, 8, 0xFF9FDEFF, false);

		int right = hasPreview() ? width - 118 : width - 8;
		if (tab == 0) renderQuests(g, mx, my, 10, 32, right);
		else renderShop(g, mx, my, 10, 32, right, tab == 1 ? Cosmetic.Type.CAPE : tab == 2 ? Cosmetic.Type.HAT : Cosmetic.Type.EMOTE);
		if (hasPreview()) renderPreview(g, mx, my, width - 112, 30, width - 6, height - 8);

		if (!status.isEmpty() && System.currentTimeMillis() < statusUntil) {
			int w = Txt.mw(status) + 16;
			Ui.card(g, (width - w) / 2, height - 26, w, 17, 8, 0xF0161226);
			Ui.ring(g, (width - w) / 2, height - 26, w, 17, 8, Theme.accent());
			Txt.menu(g, status, (width - w) / 2 + 8, height - 22, 0xFFFFFFFF, false);
		}
		dev.cry.client.gui.ScreenAnim.end(g, cry$pushed);
	}

	// ------------------------------------------------------------ quests tab

	private void renderQuests(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1) {
		var d = Progress.get();
		var quests = QuestManager.today();
		long ms = QuestManager.millisUntilReset();
		String reset = "New quests in " + (ms / 3600000) + "h " + (ms / 60000 % 60) + "m";
		Txt.menu(g, "Daily Quests", x0, y0, 0xFFFFFFFF, false);
		Txt.menu(g, reset, x0 + Txt.mw("Daily Quests") + 10, y0, Theme.textDim(), false);
		if (d.streak > 0) {
			String st = "Streak: " + d.streak + " day" + (d.streak == 1 ? "" : "s");
			Txt.menu(g, st, x1 - Txt.mw(st), y0, 0xFFFFB347, false);
		}
		int y = y0 + 14;
		String blocked = QuestManager.blockedReason();
		if (blocked != null && minecraft.player != null) {
			Ui.round(g, x0, y, x1 - x0, 16, 6, 0xB0451418);
			Ui.ring(g, x0, y, x1 - x0, 16, 6, 0x90FF5A5A);
			Txt.menu(g, "\u26a0 " + blocked, x0 + 9, y + 4, 0xFFFFB0B0, false);
			y += 20;
		}
		for (int i = 0; i < quests.size(); i++) {
			var s = quests.get(i);
			Quest q = QuestPool.get(s.id);
			if (q == null) continue;
			int h = 38;
			Ui.card(g, x0, y, x1 - x0, h, 7, s.done ? 0xC8123020 : 0xC8151224);
			int diffCol = q.difficulty() == 0 ? 0xFF55D66B : q.difficulty() == 1 ? 0xFFFFB347 : 0xFFFF5A5A;
			Ui.round(g, x0 + 4, y + 7, 2, h - 14, 1, diffCol);
			Txt.menu(g, (s.done ? "\u2714 " : "") + q.title(), x0 + 10, y + 6, s.done ? 0xFF7CFF8A : 0xFFFFFFFF, false);
			String diff = Quest.difficultyName(q.difficulty());
			int dw = Txt.mw(diff) + 8;
			Ui.round(g, x0 + 10, y + 19, dw, 12, 4, ColorUtil.withAlpha(diffCol, 60));
			Txt.menu(g, diff, x0 + 14, y + 21, diffCol, false);
			// reward
			String rw = "+" + q.reward();
			int rx = x1 - Txt.mw(rw) - 10;
			Notifications.drawTear(g, rx - 11, y + 5, 0xFF6FC8FF);
			Txt.menu(g, rw, rx, y + 6, 0xFF8FD8FF, false);
			// progress
			double amount = q.kind() == Quest.Kind.DEPTH ? 1 : q.amount();
			double prog = q.kind() == Quest.Kind.DEPTH ? (s.done ? 1 : 0) : s.progress;
			float f = (float) Math.min(1, prog / Math.max(1e-6, amount));
			boolean canReroll = !s.done && !d.rerollUsed;
			String ptxt = s.done ? "Done!" : fmt(q.kind() == Quest.Kind.DEPTH ? (s.done ? 1 : 0) : s.progress) + " / " + fmt(q.kind() == Quest.Kind.DEPTH ? 1 : q.amount());
			int px0 = x0 + 18 + dw, px1 = x1 - 10 - (canReroll ? 56 : 0) - Txt.mw(ptxt) - 8;
			Ui.round(g, px0, y + 23, px1 - px0, 4, 2, 0xFF2A2636);
			int pw = Math.round((px1 - px0) * Ui.ease("quest" + s.id, f, 6));
			if (pw >= 4) {
				Ui.glow(g, px0 + 2, y + 24, pw - 4, 2, 8, ColorUtil.withAlpha(s.done ? 0x55D66B : Theme.accentRaw(), 90));
				Ui.round(g, px0, y + 23, pw, 4, 2, s.done ? 0xFF55D66B : Theme.accent());
			}
			String pt = s.done ? "Done!" : fmt(prog) + " / " + fmt(amount);
			Txt.menu(g, pt, px1 + 6, y + 21, Theme.textDim(), false);
			// reroll
			if (!s.done && !d.rerollUsed) {
				int rbx = x1 - 52, rby = y + 18;
				boolean hov = in(mx, my, rbx, rby, x1 - 6, rby + 13);
				Ui.round(g, rbx, rby, x1 - 6 - rbx, 13, 5, Ui.mix(0xFF2A2636, Theme.accent(), Ui.hover("reroll" + i, hov)));
				Txt.menu(g, "Reroll", rbx + 7, rby + 3, 0xFFFFFFFF, false);
				final int idx = i;
				hits.add(new Hit(rbx, rby, x1 - 6, rby + 13, () -> say(QuestManager.reroll(idx) ? "Swapped! (1 reroll per day)" : "Can't reroll that")));
			}
			y += h + 5;
		}
		String all = d.allDoneBonusGiven ? "All done today! Come back tomorrow." : "Finish all 3 for +" + (QuestManager.ALL_DONE_BONUS + Math.min(100, d.streak * 10)) + " bonus Tears (more with a streak)";
		Txt.menu(g, all, x0, y + 2, Theme.textDim(), false);
		Txt.menu(g, "Quests done: " + d.totalQuestsDone + "   \u2022   Tears earned: " + d.totalTearsEarned, x0, y + 14, Theme.textDim(), false);
		Txt.menu(g, "Quests count in Survival/Adventure with no cheats or OP.", x0, y + 26, 0xFF6A6A7A, false);
	}

	private static String fmt(double v) { return v >= 100 || v == Math.floor(v) ? String.valueOf((int) Math.floor(v)) : String.format("%.1f", v); }

	// ------------------------------------------------------------ shop tabs

	private void renderShop(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, Cosmetic.Type type) {
		List<Cosmetic> items = Cosmetics.ofType(type);
		int ch = 54, gap = 6;
		int cols = Math.max(1, (x1 - x0 + gap) / (96 + gap));
		int cw = Math.min(150, (x1 - x0 + gap) / cols - gap); // fill the row
		int rows = (items.size() + cols - 1) / cols;
		int maxScroll = Math.max(0, rows * (ch + gap) - (height - y0 - 10));
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		g.enableScissor(0, y0 - 2, width, height);
		for (int i = 0; i < items.size(); i++) {
			Cosmetic c = items.get(i);
			int x = x0 + (i % cols) * (cw + gap), y = y0 + (i / cols) * (ch + gap) - scroll;
			if (y + ch < y0 || y > height) continue;
			boolean owned = Cosmetics.owned(c), eq = Cosmetics.equipped(c);
			boolean hov = in(mx, my, x, y, x + cw, y + ch) && my >= y0;
			if (hov) {
				if (type == Cosmetic.Type.CAPE) Cosmetics.previewCape = c.id();
				if (type == Cosmetic.Type.HAT) Cosmetics.previewHat = c.id();
			}
			float ck = Ui.hover("shop" + c.id(), hov);
			if (eq || ck > 0.01f) Ui.glow(g, x + 6, y + 6, cw - 12, ch - 12, 20, ColorUtil.withAlpha(Theme.accentRaw(), eq ? 110 : Math.round(80 * ck)));
			Ui.round(g, x, y, cw, ch, 7, Ui.mix(0xD0151224, 0xF0231C3D, ck));
			Ui.ring(g, x, y, cw, ch, 7, eq ? Theme.accent() : Ui.mix(0x24FFFFFF, 0x80B9A8FF, ck));
			// swatch
			if (type == Cosmetic.Type.EMOTE) {
				int col = owned ? Theme.accent() : 0xFF505060;
				for (int k = 0; k < 7; k++) g.fill(x + 8 + k, y + 7 + k / 2, x + 9 + k, y + 17 - k / 2, col);
			} else if (type == Cosmetic.Type.CAPE && dev.cry.client.cosmetics.CapeTextures.get(c.id()) != null) {
				// real cape thumbnail (its outside face)
				int sc = c.id().equals("cape_custom") ? 8 : dev.cry.client.cosmetics.CapeTextures.scale(c.id());
				var tex = dev.cry.client.cosmetics.CapeTextures.get(c.id());
				Ui.glow(g, x + 8, y + 6, 10, 15, 8, 0x90000000);
				g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, x + 8, y + 5, sc, sc, 10, 16, 10 * sc, 16 * sc, 64 * sc, 32 * sc);
			} else {
				Ui.round(g, x + 7, y + 7, 14, 14, 7, 0xFF000000 | c.color1());
				Ui.round(g, x + 13, y + 13, 8, 8, 4, 0xFF000000 | c.color2());
			}
			Txt.menu(g, Txt.fitMenuEnd(c.name(), cw - 30), x + 26, y + 6, 0xFFFFFFFF, false);
			Txt.menu(g, Txt.fitMenuEnd(c.description(), cw - 30), x + 26, y + 17, Theme.textDim(), false);
			// bottom row
			int by = y + ch - 16;
			String label; int col;
			if (confirmBuy != null && confirmBuy.equals(c.id())) { label = "Click to buy"; col = 0xFFFFB347; }
			else if (eq) { label = "Equipped"; col = 0xFF55D66B; }
			else if (owned) { label = type == Cosmetic.Type.EMOTE ? "Play" : "Equip"; col = 0xFFFFFFFF; }
			else { label = null; col = 0; }
			if (label != null) {
				Txt.menu(g, label, x + 8, by + 3, col, false);
			} else {
				boolean afford = Progress.get().tears >= c.price();
				Notifications.drawTear(g, x + 6, by + 1, afford ? 0xFF6FC8FF : 0xFF707080);
				Txt.menu(g, String.valueOf(c.price()), x + 16, by + 3, afford ? 0xFF8FD8FF : 0xFF8A5A5A, false);
			}
			if (c.id().equals("cape_custom") && owned) {
				int px = x + cw - 44;
				boolean ph = in(mx, my, px, by, x + cw - 4, by + 13);
				Ui.round(g, px, by, x + cw - 4 - px, 13, 5, ph ? Theme.accent() : 0xFF2A2636);
				Txt.menu(g, "Image", px + 7, by + 3, 0xFFFFFFFF, false);
				hits.add(new Hit(px, by, x + cw - 4, by + 13, this::pickCustomCape));
			}
			hits.add(new Hit(x, Math.max(y, y0), x + cw, y + ch, () -> clickItem(c)));
		}
		g.disableScissor();
	}

	private void clickItem(Cosmetic c) {
		if (Cosmetics.owned(c)) {
			confirmBuy = null;
			if (c.type() == Cosmetic.Type.EMOTE) {
				Emotes.play(c.id());
				if (minecraft.player != null) onClose(); else say("Join a world to play emotes");
				return;
			}
			Cosmetics.equip(c);
			if (c.id().equals("cape_custom") && Cosmetics.equipped(c) && Progress.get().customCapeFile.isEmpty()) pickCustomCape();
			return;
		}
		if (!c.id().equals(confirmBuy)) {
			if (Progress.get().tears < c.price()) { say("You need " + (c.price() - Progress.get().tears) + " more Tears. Do daily quests!"); return; }
			confirmBuy = c.id();
			return;
		}
		confirmBuy = null;
		if (Cosmetics.buy(c)) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.6F, 0.5F));
			say("Bought " + c.name() + "!");
			if (c.type() != Cosmetic.Type.EMOTE) Cosmetics.equip(c);
			Progress.save();
		}
	}

	private void pickCustomCape() {
		if (!FilePicker.pickImage(p -> {
			try {
				var dst = CapeTextures.customDir().resolve(p.getFileName().toString());
				if (!p.toAbsolutePath().equals(dst.toAbsolutePath())) Files.copy(p, dst, StandardCopyOption.REPLACE_EXISTING);
				Progress.get().customCapeFile = dst.getFileName().toString();
				Progress.get().cape = "cape_custom";
				CapeTextures.clearCustom();
				Progress.markDirty();
				say("Custom cape set!");
			} catch (Exception e) { say("Couldn't use that image"); }
		})) say("Couldn't open the file picker. Put an image in config/cryclient/capes instead.");
	}

	// ------------------------------------------------------------ preview

	private void renderPreview(GuiGraphicsExtractor g, int mx, int my, int x0, int y0, int x1, int y1) {
		previewX0 = x0; previewX1 = x1; previewY0 = y0; previewY1 = y1;
		Ui.card(g, x0, y0, x1 - x0, y1 - y0, 9, 0xA0131020);
		Ui.orb(g, (x0 + x1) / 2f, y1 - 34, (x1 - x0) * 0.42f, ColorUtil.withAlpha(Theme.accentRaw(), 70));
		Txt.menu(g, "Drag to spin", x0 + (x1 - x0 - Txt.mw("Drag to spin")) / 2, y1 - 12, 0xFF6A6A7A, false);
		if (!draggingPreview) spin += 0.4f;
		var player = minecraft.player;
		var renderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
		EntityRenderState st = renderer.createRenderState(player, 1.0F);
		st.shadowPieces.clear();
		st.outlineColor = 0;
		if (st instanceof LivingEntityRenderState ls) {
			ls.bodyRot = 180f + spin;
			ls.yRot = 0; ls.xRot = 0;
			ls.boundingBoxWidth /= ls.scale; ls.boundingBoxHeight /= ls.scale; ls.scale = 1f;
		}
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf xrot = new Quaternionf().rotateX(-0.15f);
		rot.mul(xrot);
		int size = Math.min((y1 - y0) / 3, (x1 - x0) / 2);
		g.entity(st, size, new Vector3f(0, st.boundingBoxHeight / 2f + 0.05f, 0), rot, xrot, x0, y0, x1, y1 - 14);
	}

	// ------------------------------------------------------------ input

	private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 2500; }

	private static boolean in(int mx, int my, int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		int mx = (int) e.x(), my = (int) e.y();
		if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, dbl);
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (in(mx, my, h.x0, h.y0, h.x1, h.y1)) {
				String before = confirmBuy;
				h.r.run();
				if (before != null && before.equals(confirmBuy)) confirmBuy = null;
				return true;
			}
		}
		confirmBuy = null;
		if (hasPreview() && in(mx, my, previewX0, previewY0, previewX1, previewY1)) { draggingPreview = true; return true; }
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (draggingPreview) { spin += (float) dx * 2.5f; return true; }
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) { draggingPreview = false; return super.mouseReleased(e); }

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) { scroll -= (int) (sy * 20); return true; }
}
