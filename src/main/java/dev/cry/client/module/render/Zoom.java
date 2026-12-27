package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class Zoom extends Module {
	public final NumberSetting amount = add(new NumberSetting("Zoom", "How far you zoom in (x times)", 4, 1.5, 50, 0.5));
	public final BoolSetting scroll = add(new BoolSetting("Scroll adjust", "Scroll while zoomed to change zoom", true));
	public final BoolSetting smooth = add(new BoolSetting("Smooth", "Animate the zoom in/out", true));
	public final BoolSetting slowMouse = add(new BoolSetting("Lower sensitivity", "Mouse moves slower while zoomed, so aiming isn't twitchy", true));
	public final NumberSetting slowAmount = add(new NumberSetting("Sensitivity reduction", "100% = mouse slows down exactly as much as you zoom in", 100, 10, 150, 5)).visibleWhen(slowMouse::get);
	public final BoolSetting cinematic = add(new BoolSetting("Smooth camera", "Cinematic mouse while zoomed", false));

	public float scrollFactor = 1f;
	public float current = 1f;

	private boolean forcedSmooth = false;

	public Zoom() {
		super("Zoom", "Hold your zoom key (C by default, change it in Controls) to zoom", Category.RENDER);
		setEnabled(true);
	}

	/** Multiplier for mouse movement right now (1 = normal). */
	public double mouseFactor() {
		if (!isEnabled() || !slowMouse.get() || current <= 1.001f) return 1.0;
		double zoom = 1.0 + (current - 1.0) * slowAmount.get() / 100.0;
		return 1.0 / Math.max(1.0, zoom);
	}

	@Override
	public void onTick() {
		boolean zooming = dev.cry.client.CryClient.ZOOM_KEY != null && dev.cry.client.CryClient.ZOOM_KEY.isDown() && mc.gui.screen() == null;
		if (zooming && cinematic.get() && !mc.options.smoothCamera) { mc.options.smoothCamera = true; forcedSmooth = true; }
		else if (!zooming && forcedSmooth) { mc.options.smoothCamera = false; forcedSmooth = false; }
	}
}
