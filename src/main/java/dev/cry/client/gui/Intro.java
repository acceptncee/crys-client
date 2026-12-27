package dev.cry.client.gui;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** The 3D scene that plays when the menu opens: the camera swings in while two fists uncurl, a touch, then a glide through the light into the menu. */
public final class Intro {
	/** When the fingers touch, when the menu starts showing through, and the end (seconds). */
	private static final float TOUCH = 1.95f, REVEAL = 2.58f, END = 3.02f;
	private static boolean playedThisSession = false;
	/** Tests set this to look at an exact moment. */
	public static float fixedTime = -1;

	private final Scene3D scene = new Scene3D();
	private long startedAt = 0;
	private boolean stopped = false, touched = false;

	private final long madeAt = System.nanoTime();

	private Intro() { Scene3D.load(); scene.film = HandFilm.start(); }

	/** A new playback if the setting allows it, otherwise null. */
	public static Intro start() {
		var c = ModuleManager.CLICK_GUI;
		if (c == null || c.intro.is("Off") || c.intro.is("Once per session") && playedThisSession) return null;
		playedThisSession = true;
		return new Intro();
	}

	private float time() { return fixedTime >= 0 ? fixedTime : startedAt == 0 ? 0 : (System.nanoTime() - startedAt) / 1e9f; }

	public boolean done() { return stopped || time() >= END; }
	/** True once the menu should be drawn underneath. */
	public boolean revealing() { return done() || time() >= REVEAL; }

	/** Jump to the reveal, so skipping still fades instead of cutting. */
	public void skip() {
		if (startedAt == 0) stopped = true;
		else if (time() < REVEAL) { touched = true; startedAt = System.nanoTime() - (long) (REVEAL * 1e9); }
	}

	public void stop() { stopped = true; if (scene.film != null) scene.film.stop(); }
	/** For tests: is the picture for this moment ready? */
	public boolean ready(float t) { return scene.film == null || scene.film.has(t); }

	private static void sound(net.minecraft.sounds.SoundEvent e, float pitch, float vol) {
		if (ModuleManager.CLICK_GUI.introSound.get()) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, vol));
	}

	public void draw(GuiGraphicsExtractor g, int w, int h) {
		if (startedAt == 0) {
			if (scene.film != null && !scene.film.started() && System.nanoTime() - madeAt < 600_000_000L) return; // a moment to unpack
			startedAt = System.nanoTime();
			sound(SoundEvents.CONDUIT_ACTIVATE, 1.4f, 0.30f);
		}
		if (done()) { stop(); return; }
		float t = time();
		if (!touched && t >= TOUCH) {
			touched = true;
			sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.8f);
			sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.8f);
		}
		float after = Math.max(0, t - TOUCH);
		float go = (float) Math.pow(Math.max(0, Math.min(1, (t - TOUCH - 0.02f) / 0.98f)), 2.7);
		var menu = ModuleManager.get(dev.cry.client.module.client.MainMenu.class);
		scene.lively = menu == null ? 1 : menu.lively.getFloat() / 100f;
		scene.bothOrbs = menu != null && menu.rightHand.is("Orbs");
		scene.time = t;
		scene.opening(t);
		scene.dist = scene.dist * (1 - go) + 0.012f * go;
		scene.reach = Scene3D.smooth((t - 1.30f) / (TOUCH - 1.30f));
		scene.drop *= (1 + 0.35f * Scene3D.out(after / 0.35f)) * (1 - Scene3D.smooth((after - 0.40f) / 0.35f));
		scene.light *= 1 + (after > 0 ? 1.1f * (float) Math.exp(-after * 3.2f) * Scene3D.smooth(after / 0.10f) + 0.9f * go : 0);
		scene.wave = after > 0 ? after * 4.2f : -1;
		scene.waveStrength = 0.8f;
		scene.scatter = Scene3D.smooth((after - 0.15f) / 1.1f);
		float in = Math.min(1, t / 0.28f), gone = Math.max(0, Math.min(1, (t - REVEAL) / (END - REVEAL)));
		scene.alpha = in * in * (3 - 2 * in) * (1 - gone * gone * (3 - 2 * gone));
		scene.draw(g, w, h);
	}
}
