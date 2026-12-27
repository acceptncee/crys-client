package dev.cry.client.module.world;

import dev.cry.client.hub.Notifications;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;
import dev.cry.client.setting.NumberSetting;
import dev.cry.client.util.ServerSafety;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Detaches the camera so you can fly it around while your player stays still. */
public class Freecam extends Module {
	public final NumberSetting speed = add(new NumberSetting("Speed", "How fast the camera flies", 1.0, 0.1, 5.0, 0.1));
	public final BoolSetting allowServers = add(new BoolSetting("Allow on servers",
			"Lets Freecam work on multiplayer servers. WARNING: servers like Hypixel can ban you for this.", false));

	public double x, y, z, px, py, pz;
	public float yaw, pitch;

	public Freecam() { super("Freecam", "Fly the camera around freely while your player stays put. Singleplayer only unless you allow servers.", Category.WORLD); }

	/** True while the camera is actually detached. */
	public boolean active() { return isEnabled() && mc.player != null; }

	@Override
	protected void onEnable() {
		if (mc.player == null) { setEnabled(false); return; }
		String why = blockedReason();
		if (why != null) { Notifications.push("Freecam is off", why); setEnabled(false); return; }
		Vec3 eye = mc.player.getEyePosition();
		x = px = eye.x; y = py = eye.y; z = pz = eye.z;
		yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
	}

	public String blockedReason() {
		if (ServerSafety.hypixelSafe()) return "Hypixel Safe Mode blocks Freecam on Hypixel";
		if (mc.getSingleplayerServer() == null && !allowServers.get()) return "Singleplayer only (you can allow servers in its settings)";
		return null;
	}

	@Override
	public void onTick() {
		if (mc.player == null) { setEnabled(false); return; }
		if (blockedReason() != null) { Notifications.push("Freecam turned off", blockedReason()); setEnabled(false); return; }
		px = x; py = y; pz = z;
		if (mc.gui.screen() != null) return;
		var o = mc.options;
		double f = (isDown(o.keyUp) ? 1 : 0) - (isDown(o.keyDown) ? 1 : 0);
		double s = (isDown(o.keyLeft) ? 1 : 0) - (isDown(o.keyRight) ? 1 : 0);
		double v = (isDown(o.keyJump) ? 1 : 0) - (isDown(o.keyShift) ? 1 : 0);
		double sp = speed.get() * (isDown(o.keySprint) ? 2.0 : 1.0);
		float r = yaw * Mth.DEG_TO_RAD;
		double sin = Math.sin(r), cos = Math.cos(r);
		double dx = -sin * f + cos * s, dz = cos * f + sin * s;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len > 1) { dx /= len; dz /= len; }
		x += dx * sp; z += dz * sp; y += v * sp;
	}

	/** Key mappings still track presses; only the player's movement input is blanked while in freecam. */
	private static boolean isDown(net.minecraft.client.KeyMapping k) { return k.isDown(); }

	public void turn(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Mth.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
	}
}
