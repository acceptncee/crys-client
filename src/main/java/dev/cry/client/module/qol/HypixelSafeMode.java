package dev.cry.client.module.qol;

import dev.cry.client.ModuleManager;
import dev.cry.client.hub.Notifications;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.module.world.Freecam;
import dev.cry.client.util.ServerSafety;
import java.util.ArrayList;
import java.util.List;

/** On Hypixel, switches off anything that's a grey area, and turns it back on when you leave. */
public class HypixelSafeMode extends Module {
	private final List<Module> paused = new ArrayList<>();
	private boolean wasOnHypixel = false;

	public HypixelSafeMode() {
		super("Hypixel Safe Mode", "On Hypixel, turns off Fullbright, Auto Reconnect and Freecam, then turns them back on when you leave", Category.QOL);
		setEnabled(true);
	}

	private List<Module> risky() {
		return List.of(ModuleManager.FULLBRIGHT, ModuleManager.get(AutoReconnect.class), ModuleManager.get(Freecam.class));
	}

	@Override
	public void onTick() {
		boolean on = ServerSafety.onHypixel();
		if (on) {
			List<String> names = new ArrayList<>();
			for (Module m : risky()) {
				if (m != null && m.isEnabled()) {
					m.setEnabled(false);
					if (!paused.contains(m)) paused.add(m);
					names.add(m.name);
				}
			}
			if (!names.isEmpty()) Notifications.push("Hypixel Safe Mode", "Paused: " + String.join(", ", names));
		} else if (wasOnHypixel) {
			restore();
		}
		wasOnHypixel = on;
	}

	private void restore() {
		for (Module m : paused) m.setEnabled(true);
		paused.clear();
	}

	@Override
	protected void onDisable() { restore(); }
}
