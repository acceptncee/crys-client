package dev.cry.client.module.hud;

import dev.cry.client.setting.*;
import dev.cry.client.util.ClickCounter;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class KeystrokesHud extends HudModule {
	public final BoolSetting mouse = add(new BoolSetting("Mouse buttons", "Show LMB / RMB", true));
	public final BoolSetting cps = add(new BoolSetting("CPS on buttons", "Show clicks per second under LMB/RMB", true));
	public final BoolSetting space = add(new BoolSetting("Space bar", "Show jump key", true));
	public final ColorSetting pressed = add(new ColorSetting("Pressed color", "Box color when pressed", 0xB0FFFFFF));
	public final ColorSetting idle = add(new ColorSetting("Idle color", "Box color when not pressed", 0x80000000));

	public KeystrokesHud() { super("Keystrokes", "Shows WASD, mouse and space presses", 0.88f, 0.70f); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) {
		return new int[] { sw - w - 4, sh - h - 4 };
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		int s = 22, gap = 2;
		width = s * 3 + gap * 2;
		var o = mc.options;
		key(g, o.keyUp, "W", s + gap, 0, s, s);
		key(g, o.keyLeft, "A", 0, s + gap, s, s);
		key(g, o.keyDown, "S", s + gap, s + gap, s, s);
		key(g, o.keyRight, "D", (s + gap) * 2, s + gap, s, s);
		int y = (s + gap) * 2;
		if (mouse.get()) {
			int w = (width - gap) / 2;
			button(g, o.keyAttack, "LMB", ClickCounter.leftCps(), 0, y, w, s);
			button(g, o.keyUse, "RMB", ClickCounter.rightCps(), w + gap, y, width - w - gap, s);
			y += s + gap;
		}
		if (space.get()) {
			box(g, o.keyJump.isDown(), 0, y, width, 12);
			g.fill(width / 2 - 10, y + 5, width / 2 + 10, y + 6, o.keyJump.isDown() ? 0xFF000000 : textCol());
			y += 12 + gap;
		}
		height = y - gap;
	}

	private void box(GuiGraphicsExtractor g, boolean down, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, down ? pressed.color() : idle.color());
	}

	private void key(GuiGraphicsExtractor g, KeyMapping k, String label, int x, int y, int w, int h) {
		boolean d = k.isDown();
		box(g, d, x, y, w, h);
		dev.cry.client.util.Txt.hud(g, label, x + (w - tw(label)) / 2 + 1, y + (h - 8) / 2, d ? 0xFF000000 : textCol(), shadow.get() && !d);
	}

	private void button(GuiGraphicsExtractor g, KeyMapping k, String label, int cpsVal, int x, int y, int w, int h) {
		boolean d = k.isDown();
		box(g, d, x, y, w, h);
		int c = d ? 0xFF000000 : textCol();
		if (cps.get()) {
			dev.cry.client.util.Txt.hud(g, label, x + (w - tw(label)) / 2 + 1, y + 3, c, shadow.get() && !d);
			String cs = cpsVal + " CPS";
			g.pose().pushMatrix();
			g.pose().translate(x + w / 2f, y + 13);
			g.pose().scale(0.6f, 0.6f);
			dev.cry.client.util.Txt.hud(g, cs, -tw(cs) / 2, 0, c, false);
			g.pose().popMatrix();
		} else {
			dev.cry.client.util.Txt.hud(g, label, x + (w - tw(label)) / 2 + 1, y + (h - 8) / 2, c, shadow.get() && !d);
		}
	}
}
