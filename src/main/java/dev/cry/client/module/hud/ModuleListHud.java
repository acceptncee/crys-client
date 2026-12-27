package dev.cry.client.module.hud;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.ModuleManager;
import dev.cry.client.setting.*;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ModuleListHud extends HudModule {
	public final BoolSetting rainbow = add(new BoolSetting("Rainbow", "Rainbow wave colors", true));
	public final BoolSetting sideBar = add(new BoolSetting("Side bar", "Accent line next to each name", true));
	public final BoolSetting hideHud = add(new BoolSetting("Hide HUD modules", "Don't list HUD elements", true));

	public ModuleListHud() { super("Module List", "Shows which modules are on (like Meteor's array list)", 0.85f, 0.005f); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) {
		return new int[] { sw - w - 2, 2 };
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		List<Module> on = ModuleManager.all().stream()
			.filter(m -> m.isEnabled() && m.toggleable && m != this && !(hideHud.get() && m instanceof HudModule))
			.sorted(Comparator.comparingInt((Module m) -> tw(m.name)).reversed())
			.toList();
		width = 40;
		for (Module m : on) width = Math.max(width, tw(m.name) + 4);
		height = Math.max(9, on.size() * 10);
		// right-align inside our box
		int y = 0;
		long t = System.currentTimeMillis();
		for (Module m : on) {
			int w = tw(m.name);
			int x = width - w - (sideBar.get() ? 3 : 0);
			int col = rainbow.get() ? 0xFF000000 | dev.cry.client.util.ColorUtil.hsbToRgb(((t / 30L + y * 4L) % 360) / 360f, 0.55f, 1f) : textCol();
			if (background.get()) g.fill(x - 2, y, width, y + 10, bgCol());
			dev.cry.client.util.Txt.hud(g, m.name, x, y + 1, col, shadow.get());
			if (sideBar.get()) g.fill(width - 1, y, width, y + 10, col);
			y += 10;
		}
	}
}
