package dev.cry.client.progress;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.cry.client.CryClient;
import dev.cry.client.hub.Notifications;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

/** Your Tears wallet, owned/equipped cosmetics and daily quest state. Saved in config/cryclient/progress.json. */
public final class Progress {
	public static final int WELCOME_BONUS = 250;
	public static final int DAILY_LOGIN = 20;

	public static final class Data {
		public int tears = 0;
		public boolean welcomed = false;
		public String lastLogin = "";
		public Set<String> owned = new HashSet<>();
		public String cape = "";
		public String hat = "";
		public String customCapeFile = "";
		public List<String> emoteSlots = new ArrayList<>();
		// quests
		public String questDay = "";
		public List<QuestSlot> quests = new ArrayList<>();
		public boolean allDoneBonusGiven = false;
		public boolean rerollUsed = false;
		public int streak = 0;
		public String lastAllDoneDay = "";
		public int totalQuestsDone = 0;
		public int totalTearsEarned = 0;
	}

	public static final class QuestSlot {
		public String id;
		public double progress = 0;
		public boolean done = false;
		public QuestSlot(String id) { this.id = id; }
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Data data = new Data();
	private static boolean dirty = false;
	private static int saveTimer = 0;

	private Progress() {}

	public static Data get() { return data; }

	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("cryclient").resolve("progress.json"); }

	public static void load() {
		try {
			Path f = file();
			if (Files.exists(f)) {
				Data d = GSON.fromJson(Files.readString(f), Data.class);
				if (d != null) data = d;
			}
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't read progress.json", e);
		}
		if (data.owned == null) data.owned = new HashSet<>();
		if (data.quests == null) data.quests = new ArrayList<>();
		if (data.emoteSlots == null) data.emoteSlots = new ArrayList<>();
	}

	public static void markDirty() { dirty = true; }

	public static void save() {
		try {
			Path f = file();
			Files.createDirectories(f.getParent());
			Path tmp = f.resolveSibling("progress.json.tmp");
			Files.writeString(tmp, GSON.toJson(data));
			Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
			dirty = false;
		} catch (Exception e) {
			CryClient.LOGGER.warn("Couldn't save progress.json", e);
		}
	}

	/** Called every client tick. */
	public static void tick() {
		if (dirty && ++saveTimer >= 20) { saveTimer = 0; save(); }
	}

	/** Welcome bonus + daily login bonus. Call when joining a world. */
	public static void onJoin() {
		String today = LocalDate.now().toString();
		if (!data.welcomed) {
			data.welcomed = true;
			add(WELCOME_BONUS, "Welcome to Cry Client!");
		}
		if (!today.equals(data.lastLogin)) {
			data.lastLogin = today;
			add(DAILY_LOGIN, "Daily login bonus");
		}
	}

	public static void add(int amount, String reason) {
		data.tears += amount;
		data.totalTearsEarned += Math.max(0, amount);
		markDirty();
		Notifications.push(reason, "+" + amount + " Tears");
	}

	public static boolean spend(int amount) {
		if (data.tears < amount) return false;
		data.tears -= amount;
		markDirty();
		return true;
	}

	public static boolean owns(String id) { return data.owned.contains(id); }
}
