package dev.cry.client.module.hud;

import dev.cry.client.progress.Progress;
import dev.cry.client.quest.Quest;
import dev.cry.client.quest.QuestManager;
import dev.cry.client.quest.QuestPool;
import dev.cry.client.setting.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class QuestHud extends HudModule {
	public final BoolSetting hideDone = add(new BoolSetting("Hide finished", "Only show quests you haven't done", false));
	public final BoolSetting tears = add(new BoolSetting("Show Tears", "Show your Tears balance", true));

	public QuestHud() { super("Quest Tracker", "Your daily quests and progress", 0.75f, 0.30f); setEnabled(true); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) { return new int[] { sw - w - 4, sh / 2 - h / 2 - 20 }; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		var quests = QuestManager.today();
		width = 120;
		int y = 0;
		java.util.List<Object[]> rows = new java.util.ArrayList<>();
		for (var s : quests) {
			Quest q = QuestPool.get(s.id);
			if (q == null || (hideDone.get() && s.done)) continue;
			rows.add(new Object[] { q, s });
			width = Math.max(width, tw(q.title()) + 4);
		}
		boolean paused = QuestManager.blockedReason() != null && mc.player != null;
		height = 12 + rows.size() * 18 + (tears.get() ? 11 : 0);
		bg(g);
		text(g, "Daily Quests" + (paused ? " (paused)" : ""), 0, 0, paused ? 0xFFFF8080 : labelCol());
		y = 11;
		for (Object[] r : rows) {
			Quest q = (Quest) r[0];
			var s = (Progress.QuestSlot) r[1];
			int col = s.done ? 0xFF55FF55 : textCol();
			text(g, (s.done ? "\u2714 " : "") + q.title(), 0, y, col);
			float f = (float) Math.min(1, s.progress / Math.max(1e-6, q.amount()));
			if (q.kind() == Quest.Kind.DEPTH) f = s.done ? 1 : 0;
			g.fill(0, y + 10, width, y + 12, 0x60000000);
			g.fill(0, y + 10, Math.round(width * f), y + 12, s.done ? 0xFF55FF55 : 0xFF000000 | (labelCol() & 0xFFFFFF));
			y += 18;
		}
		if (tears.get()) {
			dev.cry.client.hub.Notifications.drawTear(g, 0, y - 1, 0xFF6FC8FF);
			text(g, Progress.get().tears + " Tears", 10, y, 0xFF8FD8FF);
		}
	}
}
