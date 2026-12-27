package dev.cry.client.cosmetics;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/** Plays emotes on your player model. */
public final class Emotes {
	private static String current = null;
	private static long start = 0;
	private static CameraType prevCamera = null;
	private static double startX, startZ;

	private Emotes() {}

	public static float duration(String id) {
		return switch (id) {
			case "emote_floss" -> 8f;
			case "emote_tpose", "emote_think" -> 4f;
			case "emote_zombie" -> 6f;
			case "emote_clap", "emote_spin", "emote_cheer" -> 3f;
			default -> 2.5f;
		};
	}

	public static String current() { return current; }
	public static float time() { return (System.currentTimeMillis() - start) / 1000f; }

	public static void play(String id) {
		Minecraft mc = Minecraft.getInstance();
		Cosmetic c = Cosmetics.get(id);
		if (mc.player == null || c == null || !Cosmetics.owned(c)) return;
		stop();
		current = id;
		start = System.currentTimeMillis();
		startX = mc.player.getX(); startZ = mc.player.getZ();
		if (autoCamera() && mc.options.getCameraType().isFirstPerson()) {
			prevCamera = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
	}

	private static boolean autoCamera() {
		var m = dev.cry.client.ModuleManager.get(dev.cry.client.module.client.CosmeticsModule.class);
		return m == null || m.autoCamera.get();
	}

	public static void stop() {
		if (current == null) return;
		current = null;
		if (prevCamera != null) {
			Minecraft.getInstance().options.setCameraType(prevCamera);
			prevCamera = null;
		}
	}

	/** Each tick: stop when time's up, or when you move or attack. */
	public static void tick() {
		if (current == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) { current = null; prevCamera = null; return; }
		double dx = mc.player.getX() - startX, dz = mc.player.getZ() - startZ;
		if (time() > duration(current) || dx * dx + dz * dz > 0.04 || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()) stop();
	}

	/** Extra body turn for the spin emote (degrees). */
	public static float bodySpin() {
		return "emote_spin".equals(current) ? time() * 360f * 1.3f : 0f;
	}

	/** Called after vanilla posed the model. */
	public static void apply(HumanoidModel<?> m) {
		if (current == null) return;
		float t = time(), d = duration(current);
		// ease in/out over 0.2s so it doesn't snap
		float blend = Math.min(1f, Math.min(t, d - t) / 0.2f);
		if (blend <= 0) return;
		float s;
		switch (current) {
			case "emote_wave" -> {
				set(m.rightArm, 0, 0, 2.7f + 0.35f * Mth.sin(t * 12f), blend);
				set(m.head, -0.1f, 0, 0.1f * Mth.sin(t * 6f), blend);
			}
			case "emote_clap" -> {
				s = Mth.sin(t * 16f);
				set(m.rightArm, -1.3f, -0.55f + 0.35f * s, 0, blend);
				set(m.leftArm, -1.3f, 0.55f - 0.35f * s, 0, blend);
			}
			case "emote_dab" -> {
				set(m.head, 0.65f, 0.6f, 0, blend);
				set(m.rightArm, -2.3f, 0, 1.1f, blend);
				set(m.leftArm, -1.6f, 0.9f, 0, blend);
			}
			case "emote_salute" -> set(m.rightArm, -2.2f, 0.1f, -0.7f, blend);
			case "emote_facepalm" -> {
				set(m.rightArm, -2.1f, 0, -0.55f, blend);
				set(m.head, 0.5f + 0.05f * Mth.sin(t * 4f), 0, 0, blend);
			}
			case "emote_bow" -> {
				float b = Math.min(1f, t * 2f) * (t > d - 0.6f ? (d - t) / 0.6f : 1f);
				set(m.body, 0.7f * b, 0, 0, blend);
				set(m.head, 0.9f * b, 0, 0, blend);
				set(m.rightArm, 0.6f * b, 0, 0.1f, blend);
				set(m.leftArm, 0.6f * b, 0, -0.1f, blend);
			}
			case "emote_tpose" -> {
				set(m.rightArm, 0, 0, (float) Math.PI / 2, blend);
				set(m.leftArm, 0, 0, -(float) Math.PI / 2, blend);
			}
			case "emote_floss" -> {
				s = Mth.sin(t * 9f);
				float c = Mth.cos(t * 9f);
				set(m.rightArm, 0.45f * c, 0, 0.5f * s, blend);
				set(m.leftArm, -0.45f * c, 0, 0.5f * s, blend);
				set(m.body, 0, 0.25f * s, 0, blend);
				set(m.rightLeg, 0, 0, -0.12f * s, blend);
				set(m.leftLeg, 0, 0, -0.12f * s, blend);
			}
			case "emote_spin" -> {
				set(m.rightArm, 0, 0, 1.2f, blend);
				set(m.leftArm, 0, 0, -1.2f, blend);
			}
			case "emote_cheer" -> {
				s = Math.abs(Mth.sin(t * 9f));
				set(m.rightArm, 0, 0, 2.5f + 0.4f * s, blend);
				set(m.leftArm, 0, 0, -2.5f - 0.4f * s, blend);
				set(m.head, -0.25f, 0, 0, blend);
			}
			case "emote_think" -> {
				set(m.rightArm, -1.85f, 0.1f, -0.75f, blend);
				set(m.leftArm, -0.9f, 0.5f, 0.1f, blend);
				set(m.head, 0.25f, 0.15f * Mth.sin(t * 1.5f), 0.12f, blend);
			}
			case "emote_zombie" -> {
				s = Mth.sin(t * 2.5f);
				set(m.rightArm, -1.57f + 0.1f * s, 0, 0, blend);
				set(m.leftArm, -1.57f - 0.1f * s, 0, 0, blend);
				set(m.head, 0.2f, 0, 0.25f * s, blend);
			}
			default -> {}
		}
	}

	private static void set(net.minecraft.client.model.geom.ModelPart p, float x, float y, float z, float blend) {
		p.xRot = Mth.lerp(blend, p.xRot, x);
		p.yRot = Mth.lerp(blend, p.yRot, y);
		p.zRot = Mth.lerp(blend, p.zRot, z);
	}

	/** Emotes you own, in shop order. */
	public static java.util.List<Cosmetic> owned() {
		return Cosmetics.ofType(Cosmetic.Type.EMOTE).stream().filter(Cosmetics::owned).toList();
	}
}
