package dev.cry.client.quest;

import dev.cry.client.hub.Notifications;
import dev.cry.client.progress.Progress;
import dev.cry.client.progress.Progress.QuestSlot;
import java.time.LocalDate;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/** Picks today's quests and tracks progress from what you do in game (all client-side). */
public final class QuestManager {
	public static final int ALL_DONE_BONUS = 50;

	private static final Minecraft mc = Minecraft.getInstance();
	private static final Map<Integer, Long> recentHits = new HashMap<>();
	private static final Map<Integer, Entity> hitEntities = new HashMap<>();
	private static Map<Item, Integer> lastInv = null;
	private static double lastX, lastY, lastZ;
	private static boolean havePos = false;
	private static boolean wasSleeping = false, wasOnGround = true;
	private static double lastJumpY = 0;
	private static Item eatingItem = null;
	private static int eatingCount = 0;

	private QuestManager() {}

	// ------------------------------------------------------------ daily set

	public static List<QuestSlot> today() {
		ensureToday();
		return Progress.get().quests;
	}

	public static void ensureToday() {
		var d = Progress.get();
		String today = LocalDate.now().toString();
		if (today.equals(d.questDay) && d.quests.size() == 3) return;
		d.questDay = today;
		d.quests = new ArrayList<>();
		Random r = new Random(LocalDate.now().toEpochDay() * 7919L + d.totalTearsEarned);
		for (int diff = 0; diff < 3; diff++) {
			List<Quest> pool = QuestPool.ofDifficulty(diff);
			d.quests.add(new QuestSlot(pool.get(r.nextInt(pool.size())).id()));
		}
		d.allDoneBonusGiven = false;
		d.rerollUsed = false;
		Progress.markDirty();
	}

	/** Swap one unfinished quest for another of the same difficulty (once per day). */
	public static boolean reroll(int index) {
		var d = Progress.get();
		if (d.rerollUsed || index < 0 || index >= d.quests.size() || d.quests.get(index).done) return false;
		Quest old = QuestPool.get(d.quests.get(index).id);
		List<Quest> pool = new ArrayList<>(QuestPool.ofDifficulty(old.difficulty()));
		pool.removeIf(q -> d.quests.stream().anyMatch(s -> s.id.equals(q.id())));
		if (pool.isEmpty()) return false;
		d.quests.set(index, new QuestSlot(pool.get(new Random().nextInt(pool.size())).id()));
		d.rerollUsed = true;
		Progress.markDirty();
		return true;
	}

	public static long millisUntilReset() {
		java.time.ZonedDateTime now = java.time.ZonedDateTime.now();
		return java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.getZone())).toMillis();
	}

	// ------------------------------------------------------------ progress

	private static boolean counts() { return blockedReason() == null; }

	/** Why quests aren't counting right now, or null if they are. */
	public static String blockedReason() {
		if (mc.player == null || mc.gameMode == null) return "Join a world or server to make progress";
		GameType m = mc.gameMode.getPlayerMode();
		if (m != GameType.SURVIVAL && m != GameType.ADVENTURE) return "Quests only count in Survival or Adventure";
		var sp = mc.getSingleplayerServer();
		if (sp != null && sp.getWorldData().isAllowCommands()) return "Quests are off in worlds with cheats enabled";
		if (sp != null && sp.isPublished() && sp.getGuestCommandAccess()) return "Quests are off while friends can use cheats";
		if (mc.player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
			return sp != null ? "Quests are off in worlds with cheats enabled" : "Quests are off while you have OP on this server";
		return null;
	}

	static void progress(Quest.Kind kind, String target, double amount) {
		if (!counts() || amount <= 0) return;
		ensureToday();
		var d = Progress.get();
		boolean changed = false;
		for (QuestSlot s : d.quests) {
			if (s.done) continue;
			Quest q = QuestPool.get(s.id);
			if (q == null || q.kind() != kind) continue;
			if (!q.targets().isEmpty() && !q.targets().contains(target)) continue;
			s.progress = Math.min(q.amount(), s.progress + amount);
			changed = true;
			if (s.progress >= q.amount()) {
				s.done = true;
				d.totalQuestsDone++;
				Progress.add(q.reward(), "Quest complete: " + q.title());
			}
		}
		if (changed) {
			Progress.markDirty();
			if (!d.allDoneBonusGiven && d.quests.stream().allMatch(s -> s.done)) {
				d.allDoneBonusGiven = true;
				String yesterday = LocalDate.now().minusDays(1).toString();
				d.streak = yesterday.equals(d.lastAllDoneDay) ? d.streak + 1 : 1;
				d.lastAllDoneDay = LocalDate.now().toString();
				int bonus = ALL_DONE_BONUS + Math.min(100, (d.streak - 1) * 10);
				Progress.add(bonus, "All daily quests done! Streak: " + d.streak);
			}
		}
	}

	/** Special-case: DEPTH quests store the Y level in amount and finish when you go below it. */
	private static void depth(double y) {
		if (!counts()) return;
		ensureToday();
		for (QuestSlot s : Progress.get().quests) {
			Quest q = QuestPool.get(s.id);
			if (q != null && !s.done && q.kind() == Quest.Kind.DEPTH && y < q.amount()) {
				s.progress = q.amount() - 1; // mark reached
				progressComplete(s, q);
			}
		}
	}

	private static void progressComplete(QuestSlot s, Quest q) {
		s.done = true;
		Progress.get().totalQuestsDone++;
		Progress.add(q.reward(), "Quest complete: " + q.title());
		var d = Progress.get();
		if (!d.allDoneBonusGiven && d.quests.stream().allMatch(x -> x.done)) {
			d.allDoneBonusGiven = true;
			String yesterday = LocalDate.now().minusDays(1).toString();
			d.streak = yesterday.equals(d.lastAllDoneDay) ? d.streak + 1 : 1;
			d.lastAllDoneDay = LocalDate.now().toString();
			Progress.add(ALL_DONE_BONUS + Math.min(100, (d.streak - 1) * 10), "All daily quests done! Streak: " + d.streak);
		}
		Progress.markDirty();
	}

	// ------------------------------------------------------------ hooks

	public static void onBlockBroken(BlockState state) {
		String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
		if (state.is(BlockTags.LOGS)) progress(Quest.Kind.MINE, "tag:logs", 1);
		progress(Quest.Kind.MINE, id, 1);
	}

	public static void onBlockPlaced() { progress(Quest.Kind.PLACE, "", 1); }

	public static void onAttack(Entity e) {
		if (e instanceof LivingEntity) { recentHits.put(e.getId(), System.currentTimeMillis()); hitEntities.put(e.getId(), e); }
	}

	public static void tick() {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) { havePos = false; lastInv = null; return; }

		// kills: something we hit recently died
		long now = System.currentTimeMillis();
		Iterator<Map.Entry<Integer, Long>> it = recentHits.entrySet().iterator();
		while (it.hasNext()) {
			var en = it.next();
			Entity e = hitEntities.get(en.getKey());
			if (now - en.getValue() > 5000 || e == null) { it.remove(); hitEntities.remove(en.getKey()); continue; }
			if (e instanceof LivingEntity le && (le.isDeadOrDying() || le.isRemoved())) {
				progress(Quest.Kind.KILL, BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), 1);
				it.remove();
				hitEntities.remove(en.getKey());
			}
		}

		// movement
		if (havePos) {
			double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > 0 && dist < 10) {
				Entity v = p.getVehicle();
				if (v != null) {
					String vt = BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).getPath();
					progress(Quest.Kind.RIDE, v instanceof AbstractBoat ? "tag:boats" : vt, dist);
				} else if (p.isSwimming() || p.isInWater()) {
					progress(Quest.Kind.TRAVEL, "swim", dist);
				} else if (p.onGround()) {
					progress(Quest.Kind.TRAVEL, "walk", dist);
					if (p.isSprinting()) progress(Quest.Kind.TRAVEL, "sprint", dist);
				}
			}
		}
		lastX = p.getX(); lastY = p.getY(); lastZ = p.getZ(); havePos = true;

		// jump
		if (wasOnGround && !p.onGround() && p.getY() > lastJumpY + 0.05 && p.getVehicle() == null && !p.isInWater() && !p.getAbilities().flying) progress(Quest.Kind.JUMP, "", 1);
		lastJumpY = p.getY();
		wasOnGround = p.onGround();

		// depth + dimension
		depth(p.getY());
		progress(Quest.Kind.DIMENSION, mc.level.dimension().identifier().getPath(), 1);

		// sleep
		if (p.isSleeping() && !wasSleeping) progress(Quest.Kind.SLEEP, "", 1);
		wasSleeping = p.isSleeping();

		// eating
		if (p.isUsingItem() && p.getUseItem().has(DataComponents.FOOD)) {
			eatingItem = p.getUseItem().getItem();
			eatingCount = count(p, eatingItem);
		} else if (eatingItem != null) {
			if (count(p, eatingItem) < eatingCount) progress(Quest.Kind.EAT, "", 1);
			eatingItem = null;
		}

		// item pickups (not while moving items around in a chest/inventory)
		Map<Item, Integer> inv = snapshot(p);
		if (lastInv != null && !(mc.gui.screen() instanceof AbstractContainerScreen<?>)) {
			boolean fishing = p.getMainHandItem().is(Items.FISHING_ROD) || p.getOffhandItem().is(Items.FISHING_ROD);
			for (var en : inv.entrySet()) {
				int gain = en.getValue() - lastInv.getOrDefault(en.getKey(), 0);
				if (gain <= 0) continue;
				Item item = en.getKey();
				progress(Quest.Kind.COLLECT, BuiltInRegistries.ITEM.getKey(item).getPath(), gain);
				if (fishing && (item == Items.COD || item == Items.SALMON || item == Items.TROPICAL_FISH || item == Items.PUFFERFISH)) progress(Quest.Kind.FISH, "", gain);
			}
		}
		lastInv = inv;
	}

	private static int count(LocalPlayer p, Item item) {
		int c = 0;
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) { ItemStack s = inv.getItem(i); if (s.is(item)) c += s.getCount(); }
		return c;
	}

	private static Map<Item, Integer> snapshot(LocalPlayer p) {
		Map<Item, Integer> m = new HashMap<>();
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (!s.isEmpty()) m.merge(s.getItem(), s.getCount(), Integer::sum);
		}
		return m;
	}
}
