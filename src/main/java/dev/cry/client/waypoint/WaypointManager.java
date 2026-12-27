package dev.cry.client.waypoint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.cry.client.CryClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Waypoints are saved per server (by address) or per singleplayer world. */
public final class WaypointManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static final int[] COLORS = { 0xFF7C5CFF, 0xFF55FFFF, 0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00, 0xFFFF5555, 0xFFFF55FF, 0xFFFFFFFF };

	private static List<Waypoint> list = new ArrayList<>();
	private static String key = null;

	private WaypointManager() {}

	public static List<Waypoint> all() { ensureLoaded(); return list; }

	public static String dimension() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? "?" : mc.level.dimension().identifier().toString();
	}

	private static String currentKey() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getCurrentServer() != null) return "server_" + mc.getCurrentServer().ip;
		if (mc.getSingleplayerServer() != null) return "world_" + mc.getSingleplayerServer().getWorldData().getLevelName();
		return null;
	}

	public static void ensureLoaded() {
		String k = currentKey();
		if (k == null) { list = new ArrayList<>(); key = null; return; }
		if (k.equals(key)) return;
		key = k;
		list = new ArrayList<>();
		Path p = file(k);
		if (Files.exists(p)) {
			try {
				List<Waypoint> l = GSON.fromJson(Files.readString(p), new TypeToken<List<Waypoint>>() {}.getType());
				if (l != null) list = new ArrayList<>(l);
			} catch (Exception e) { CryClient.LOGGER.warn("Couldn't read waypoints {}", p, e); }
		}
	}

	public static void save() {
		if (key == null) return;
		try {
			Path p = file(key);
			Files.createDirectories(p.getParent());
			Files.writeString(p, GSON.toJson(list));
		} catch (Exception e) { CryClient.LOGGER.warn("Couldn't save waypoints", e); }
	}

	private static Path file(String k) {
		String safe = k.replaceAll("[^A-Za-z0-9._-]", "_");
		return FabricLoader.getInstance().getConfigDir().resolve("cryclient").resolve("waypoints").resolve(safe + ".json");
	}

	public static Waypoint addHere(String name) {
		ensureLoaded();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return null;
		BlockPos p = mc.player.blockPosition();
		if (name == null || name.isBlank()) name = "Waypoint " + (list.size() + 1);
		Waypoint w = new Waypoint(name, p.getX(), p.getY(), p.getZ(), dimension(), COLORS[list.size() % COLORS.length]);
		list.add(w);
		save();
		return w;
	}

	public static void addDeath(BlockPos p) {
		ensureLoaded();
		list.removeIf(w -> w.death);
		Waypoint w = new Waypoint("Death", p.getX(), p.getY(), p.getZ(), dimension(), 0xFFFF5555);
		w.death = true;
		list.add(w);
		save();
	}

	public static void remove(Waypoint w) { list.remove(w); save(); }
}
