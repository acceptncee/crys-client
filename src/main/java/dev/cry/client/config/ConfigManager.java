package dev.cry.client.config;

import com.google.gson.*;
import dev.cry.client.CryClient;
import dev.cry.client.ModuleManager;
import dev.cry.client.module.Module;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/** Saves every module to config/cryclient/profiles/&lt;profile&gt;.json. */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("cryclient");
	private static final Path PROFILES = DIR.resolve("profiles");
	private static final Path MAIN = DIR.resolve("cryclient.json");

	public static String profile = "default";
	public static final JsonObject guiState = new JsonObject();

	private ConfigManager() {}

	public static void load() {
		migrateOldFolder();
		backup();
		try {
			Files.createDirectories(PROFILES);
			if (Files.exists(MAIN)) {
				JsonObject o = JsonParser.parseString(Files.readString(MAIN)).getAsJsonObject();
				if (o.has("profile")) profile = o.get("profile").getAsString();
				if (o.has("gui")) o.getAsJsonObject("gui").entrySet().forEach(e -> guiState.add(e.getKey(), e.getValue()));
			}
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't read Cry Client main config", e);
		}
		loadProfile(profile);
	}

	public static void loadProfile(String name) {
		Path p = PROFILES.resolve(safe(name) + ".json");
		profile = safe(name);
		if (!Files.exists(p)) return;
		try {
			JsonObject o = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
			for (Module m : ModuleManager.all()) {
				if (o.has(m.name)) {
					try { m.load(o.getAsJsonObject(m.name)); }
					catch (Exception ex) { CryClient.LOGGER.warn("Bad config for {}", m.name, ex); }
				}
			}
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't read profile {}", name, e);
		}
	}

	public static void save() {
		try {
			Files.createDirectories(PROFILES);
			JsonObject o = new JsonObject();
			for (Module m : ModuleManager.all()) o.add(m.name, m.save());
			String json = GSON.toJson(o);
			lastSaved = json;
			writeAtomic(PROFILES.resolve(profile + ".json"), json);
			JsonObject main = new JsonObject();
			main.addProperty("profile", profile);
			main.add("gui", guiState);
			writeAtomic(MAIN, GSON.toJson(main));
		} catch (IOException e) {
			CryClient.LOGGER.warn("Couldn't save Cry Client config", e);
		}
	}

	private static String lastSaved = null;
	private static int checkTimer = 0;

	/** Called every tick: saves within ~1 second of any change, so nothing is lost if the game crashes. */
	public static void autosave() {
		if (++checkTimer < 20) return;
		checkTimer = 0;
		try {
			JsonObject o = new JsonObject();
			for (Module m : ModuleManager.all()) o.add(m.name, m.save());
			String json = GSON.toJson(o);
			if (!json.equals(lastSaved)) save();
		} catch (Exception e) {
			CryClient.LOGGER.warn("Autosave failed", e);
		}
	}

	/** Write to a temp file then swap it in, so a crash mid-save can't corrupt your settings. */
	private static void writeAtomic(Path target, String content) throws IOException {
		Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
		Files.writeString(tmp, content, StandardCharsets.UTF_8);
		try {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	/** Settings from the old "Cryo Client" name get copied over automatically. */
	private static void migrateOldFolder() {
		Path old = FabricLoader.getInstance().getConfigDir().resolve("cryo");
		if (Files.exists(MAIN) || !Files.exists(old)) return;
		try (Stream<Path> walk = Files.walk(old)) {
			for (Path src : walk.toList()) {
				Path rel = old.relativize(src);
				String r = rel.toString().equals("cryo.json") ? "cryclient.json" : rel.toString();
				Path dst = DIR.resolve(r);
				if (Files.isDirectory(src)) Files.createDirectories(dst);
				else if (!Files.exists(dst)) Files.copy(src, dst);
			}
			CryClient.LOGGER.info("Copied settings from the old Cryo config folder");
		} catch (IOException e) {
			CryClient.LOGGER.warn("Couldn't copy old Cryo settings", e);
		}
	}

	/** Keeps the last 10 copies of your settings in config/cryclient/backups. */
	private static void backup() {
		try {
			if (!Files.exists(PROFILES)) return;
			Path dir = DIR.resolve("backups").resolve(java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")));
			Files.createDirectories(dir);
			try (Stream<Path> s = Files.list(PROFILES)) {
				for (Path p : s.filter(p -> p.toString().endsWith(".json")).toList()) Files.copy(p, dir.resolve(p.getFileName()), StandardCopyOption.REPLACE_EXISTING);
			}
			if (Files.exists(MAIN)) Files.copy(MAIN, dir.resolve("cryclient.json"), StandardCopyOption.REPLACE_EXISTING);
			try (Stream<Path> s = Files.list(DIR.resolve("backups"))) {
				List<Path> all = s.sorted().toList();
				for (int i = 0; i < all.size() - 10; i++) deleteTree(all.get(i));
			}
		} catch (IOException e) {
			CryClient.LOGGER.warn("Couldn't back up settings", e);
		}
	}

	private static void deleteTree(Path p) throws IOException {
		try (Stream<Path> w = Files.walk(p)) {
			for (Path x : w.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(x);
		}
	}

	public static Path folder() { return DIR; }

	/** Save current settings, then switch to (and load) another profile. New profiles start as a copy. */
	public static void switchProfile(String name) {
		save();
		String n = safe(name);
		boolean exists = Files.exists(PROFILES.resolve(n + ".json"));
		profile = n;
		if (exists) loadProfile(n); else save();
	}

	public static List<String> profiles() {
		List<String> out = new ArrayList<>();
		try (Stream<Path> s = Files.list(PROFILES)) {
			s.map(p -> p.getFileName().toString()).filter(f -> f.endsWith(".json")).map(f -> f.substring(0, f.length() - 5)).sorted().forEach(out::add);
		} catch (IOException ignored) {}
		if (!out.contains(profile)) out.add(profile);
		return out;
	}

	/** Rename the current profile. Returns false if the name is taken or empty. */
	public static boolean renameProfile(String newName) {
		String n = safe(newName);
		if (n.equals(profile)) return true;
		if (Files.exists(PROFILES.resolve(n + ".json"))) return false;
		save();
		try {
			Files.move(PROFILES.resolve(profile + ".json"), PROFILES.resolve(n + ".json"));
		} catch (IOException e) {
			CryClient.LOGGER.warn("Couldn't rename profile", e);
			return false;
		}
		profile = n;
		save();
		return true;
	}

	public static void deleteProfile(String name) {
		if (name.equals("default")) return;
		try { Files.deleteIfExists(PROFILES.resolve(safe(name) + ".json")); } catch (IOException ignored) {}
		if (profile.equals(name)) { profile = "default"; loadProfile("default"); }
	}

	public static String safe(String s) {
		String r = s.trim().replaceAll("[^A-Za-z0-9 _-]", "");
		return r.isEmpty() ? "default" : r;
	}
}
