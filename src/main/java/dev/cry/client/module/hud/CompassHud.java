package dev.cry.client.module.hud;

import dev.cry.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** A horizontal compass strip like in modern games. */
public class CompassHud extends HudModule {
	public final NumberSetting widthSetting = add(new NumberSetting("Width", "How wide the strip is", 160, 80, 300, 10));
	public CompassHud() { super("Compass", "Horizontal compass at the top of the screen", 0.5f, 0.01f); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) { return new int[] { (sw - w) / 2, 2 }; }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		width = widthSetting.getInt();
		height = 18;
		bg(g);
		float yaw = mc.player == null ? 0 : Mth.wrapDegrees(mc.player.getYRot());
		float pxPerDeg = 1.2f;
		int mid = width / 2;
		String[] names = { "S", "SW", "W", "NW", "N", "NE", "E", "SE" };
		for (int deg = -180; deg < 540; deg += 15) {
			float diff = Mth.wrapDegrees(deg - yaw);
			float x = mid + diff * pxPerDeg;
			if (x < 2 || x > width - 2) continue;
			int ideg = Math.floorMod(deg, 360);
			if (deg < 0 || deg >= 360) continue;
			boolean major = ideg % 45 == 0;
			if (major) {
				String n = names[ideg / 45];
				boolean cardinal = n.length() == 1;
				int col = cardinal ? (n.equals("N") ? 0xFFFF5555 : textCol()) : labelCol();
				text(g, n, (int) x - tw(n) / 2, 0, col);
			} else {
				g.fill((int) x, 4, (int) x + 1, 8, 0x90FFFFFF);
			}
		}
		g.fill(mid, 10, mid + 1, 17, labelCol());
		String deg = String.valueOf(Math.round(Mth.wrapDegrees(yaw + 180) + 180) % 360);
		text(g, deg, mid - tw(deg) / 2 + 3 + 6, 10, textCol());
	}
}
