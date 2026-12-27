package dev.cry.client.waypoint;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.world.Waypoints;
import dev.cry.client.util.ColorUtil;
import dev.cry.client.util.Txt;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws waypoints on the HUD by projecting their world position onto the screen. */
public final class WaypointRenderer {
	private WaypointRenderer() {}

	/** Projects a world point. Returns {x, y, inFront(1/0)} in GUI pixels, or null if the camera isn't ready. */
	public static float[] project(Minecraft mc, Camera cam, double wx, double wy, double wz, int sw, int sh) {
		Vec3 cp = cam.position();
		Vector3f v = new Vector3f((float) (wx - cp.x), (float) (wy - cp.y), (float) (wz - cp.z));
		new Quaternionf(cam.rotation()).conjugate().transform(v); // into camera space (forward = -Z)
		float fov = (float) Math.toRadians(cam.getFov());
		float t = (float) Math.tan(fov / 2f);
		float aspect = (float) sw / sh;
		float depth = -v.z;
		boolean front = depth > 0.05f;
		float d = Math.max(Math.abs(depth), 0.05f);
		float nx = (v.x / d) / (t * aspect), ny = (v.y / d) / t;
		if (!front) { nx = -nx; ny = -ny; }
		return new float[] { (nx + 1f) / 2f * sw, (1f - ny) / 2f * sh, front ? 1 : 0, v.x, v.y };
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		Waypoints mod = ModuleManager.get(Waypoints.class);
		if (!ModuleManager.on(mod) || mc.player == null || mc.level == null || mc.gui.hud.isHidden()) return;
		Camera cam = mc.gameRenderer.mainCamera();
		if (!cam.isInitialized()) return;
		String dim = WaypointManager.dimension();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Vec3 eye = cam.position();
		float scale = mod.scale.getFloat();

		for (Waypoint w : WaypointManager.all()) {
			if (!w.visible || !w.dimension.equals(dim)) continue;
			double cx = w.x + 0.5, cy = w.y + 0.5, cz = w.z + 0.5;
			double dist = Math.sqrt(eye.distanceToSqr(cx, cy, cz));
			if (mod.maxDistance.get() > 0 && dist > mod.maxDistance.get()) continue;

			float[] p = project(mc, cam, cx, cy, cz, sw, sh);
			boolean front = p[2] > 0;
			boolean onScreen = front && p[0] >= 0 && p[0] <= sw && p[1] >= 0 && p[1] <= sh;
			int col = w.color | 0xFF000000;

			if (mod.beam.get() && front) {
				float[] top = project(mc, cam, cx, cy + 256, cz, sw, sh);
				if (top[2] > 0) beam(g, p[0], p[1], top[0], top[1], col);
			}

			float x = p[0], y = p[1];
			if (!onScreen) {
				if (!mod.edge.get()) continue;
				// push to the screen edge in the direction of the waypoint
				float dx = p[0] - sw / 2f, dy = p[1] - sh / 2f;
				if (!front && Math.abs(dx) < 1 && Math.abs(dy) < 1) dy = 1;
				float k = Math.min((sw / 2f - 14) / Math.max(1e-3f, Math.abs(dx)), (sh / 2f - 14) / Math.max(1e-3f, Math.abs(dy)));
				x = sw / 2f + dx * k;
				y = sh / 2f + dy * k;
			}

			String label = w.name;
			String sub = mod.distance.get() ? (dist >= 1000 ? String.format("%.1fk", dist / 1000) : (int) dist + "m") : null;
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(scale, scale);
			// diamond marker
			for (int i = 0; i < 4; i++) g.fill(-i, -4 + i, i + 1, -3 + i, col);
			for (int i = 0; i < 4; i++) g.fill(-3 + i, i, 4 - i, i + 1, col);
			if (onScreen || mod.edge.get()) {
				int lw = Txt.hw(label), bgA = (int) (mod.opacity.getFloat() * 2.55f);
				int bw = Math.max(lw, sub == null ? 0 : Txt.hw(sub));
				int top = -18 - (sub == null ? 0 : 10);
				g.fill(-bw / 2 - 3, top - 2, bw / 2 + 3, -7, bgA << 24);
				Txt.hud(g, label, -lw / 2, top, col, true);
				if (sub != null) Txt.hud(g, sub, -Txt.hw(sub) / 2, top + 10, 0xFFDDDDDD, true);
			}
			g.pose().popMatrix();
		}
	}

	private static void beam(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int col) {
		float len = (float) Math.hypot(x1 - x0, y1 - y0);
		int steps = Math.max(1, (int) (len / 2));
		int c = ColorUtil.withAlpha(col, 110);
		for (int i = 0; i < steps; i++) {
			float f = i / (float) steps;
			int x = Math.round(x0 + (x1 - x0) * f), y = Math.round(y0 + (y1 - y0) * f);
			if (y < -4 || y > g.guiHeight() + 4) continue;
			g.fill(x - 1, y, x + 1, y + 2, c);
		}
	}

	public static void toast(String s) {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7b[Cry] \u00a7f" + s));
	}
}
