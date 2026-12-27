package dev.cry.client.module.world;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import dev.cry.client.waypoint.WaypointScreen;

public class Waypoints extends Module {
	public final BoolSetting beam = add(new BoolSetting("Beam", "A light beam going up from each waypoint", true));
	public final BoolSetting distance = add(new BoolSetting("Show distance", "Show how far away it is", true));
	public final BoolSetting edge = add(new BoolSetting("Edge arrows", "Point to waypoints that are off-screen", true));
	public final BoolSetting death = add(new BoolSetting("Death waypoints", "Automatically mark where you died", true));
	public final NumberSetting maxDistance = add(new NumberSetting("Max distance", "Hide waypoints further than this (0 = no limit)", 0, 0, 10000, 100));
	public final NumberSetting scale = add(new NumberSetting("Size", "Label size", 1.0, 0.5, 2.0, 0.05));
	public final NumberSetting opacity = add(new NumberSetting("Background opacity", "Label background", 55, 0, 100, 5));

	public Waypoints() {
		super("Waypoints", "Mark places and see them through the world. Press B to add one, J to manage (change in Controls).", Category.WORLD);
		setEnabled(true);
		add(new ActionSetting("Manage waypoints", "Add, rename, recolor, hide or delete waypoints", () -> mc.gui.setScreen(new WaypointScreen(mc.gui.screen()))));
		add(new ActionSetting("Add waypoint here", "Mark where you're standing", () -> {
			var w = dev.cry.client.waypoint.WaypointManager.addHere(null);
			if (w != null) dev.cry.client.waypoint.WaypointRenderer.toast("Added " + w.name);
		}));
	}
}
