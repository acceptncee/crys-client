package dev.cry.client.quest;

import dev.cry.client.quest.Quest.Kind;
import java.util.*;

/** Every quest that can show up. Daily quests: one easy, one medium, one hard. */
public final class QuestPool {
	public static final List<Quest> ALL = new ArrayList<>();
	private static final Map<String, Quest> BY_ID = new HashMap<>();

	static {
		// ---- easy
		add("mine_stone", "Mine 64 stone", Kind.MINE, Set.of("stone", "cobblestone", "deepslate", "cobbled_deepslate", "andesite", "diorite", "granite", "tuff"), 64, 0, 30);
		add("chop_logs", "Chop 32 logs", Kind.MINE, Set.of("tag:logs"), 32, 0, 30);
		add("eat_food", "Eat 5 foods", Kind.EAT, Set.of(), 5, 0, 25);
		add("walk_1000", "Walk 1,000 blocks", Kind.TRAVEL, Set.of("walk"), 1000, 0, 30);
		add("sleep", "Sleep in a bed", Kind.SLEEP, Set.of(), 1, 0, 25);
		add("place_100", "Place 100 blocks", Kind.PLACE, Set.of(), 100, 0, 30);
		add("kill_zombies", "Kill 5 zombies", Kind.KILL, Set.of("zombie", "husk", "drowned", "zombie_villager"), 5, 0, 35);
		add("fish_3", "Catch 3 fish", Kind.FISH, Set.of(), 3, 0, 35);
		add("jump_100", "Jump 100 times", Kind.JUMP, Set.of(), 100, 0, 25);
		add("wheat_32", "Harvest 32 wheat", Kind.COLLECT, Set.of("wheat"), 32, 0, 30);
		add("mine_sand", "Dig 64 dirt, sand or gravel", Kind.MINE, Set.of("dirt", "grass_block", "sand", "red_sand", "gravel", "coarse_dirt", "mud"), 64, 0, 25);
		// ---- medium
		add("mine_iron", "Mine 16 iron ore", Kind.MINE, Set.of("iron_ore", "deepslate_iron_ore"), 16, 1, 75);
		add("mine_coal", "Mine 32 coal ore", Kind.MINE, Set.of("coal_ore", "deepslate_coal_ore"), 32, 1, 70);
		add("kill_skeletons", "Kill 10 skeletons", Kind.KILL, Set.of("skeleton", "stray", "bogged"), 10, 1, 80);
		add("kill_creepers", "Kill 5 creepers", Kind.KILL, Set.of("creeper"), 5, 1, 80);
		add("kill_spiders", "Kill 8 spiders", Kind.KILL, Set.of("spider", "cave_spider"), 8, 1, 75);
		add("ride_horse", "Ride a horse 200 blocks", Kind.RIDE, Set.of("horse", "donkey", "mule", "skeleton_horse", "zombie_horse"), 200, 1, 80);
		add("ride_camel", "Ride a camel 100 blocks", Kind.RIDE, Set.of("camel", "camel_husk"), 100, 1, 90);
		add("swim_300", "Swim 300 blocks", Kind.TRAVEL, Set.of("swim"), 300, 1, 70);
		add("sprint_2000", "Sprint 2,000 blocks", Kind.TRAVEL, Set.of("sprint"), 2000, 1, 70);
		add("deep", "Go below Y -50", Kind.DEPTH, Set.of(), -50, 1, 60);
		add("mine_copper", "Mine 24 copper ore", Kind.MINE, Set.of("copper_ore", "deepslate_copper_ore"), 24, 1, 65);
		add("mine_redstone", "Mine 16 redstone ore", Kind.MINE, Set.of("redstone_ore", "deepslate_redstone_ore"), 16, 1, 70);
		// ---- hard
		add("mine_diamonds", "Mine 16 diamonds", Kind.MINE, Set.of("diamond_ore", "deepslate_diamond_ore"), 16, 2, 200);
		add("nether", "Visit the Nether", Kind.DIMENSION, Set.of("the_nether"), 1, 2, 150);
		add("kill_endermen", "Kill 3 endermen", Kind.KILL, Set.of("enderman"), 3, 2, 160);
		add("debris", "Mine 4 ancient debris", Kind.MINE, Set.of("ancient_debris"), 4, 2, 220);
		add("ride_boat", "Ride a boat 500 blocks", Kind.RIDE, Set.of("tag:boats"), 500, 2, 130);
		add("kill_witch", "Kill a witch", Kind.KILL, Set.of("witch"), 1, 2, 150);
		add("mine_gold", "Mine 12 gold ore", Kind.MINE, Set.of("gold_ore", "deepslate_gold_ore", "nether_gold_ore"), 12, 2, 140);
		add("mine_emerald", "Mine 3 emerald ore", Kind.MINE, Set.of("emerald_ore", "deepslate_emerald_ore"), 3, 2, 180);
		add("kill_blaze", "Kill 5 blazes", Kind.KILL, Set.of("blaze"), 5, 2, 170);
		add("end", "Visit the End", Kind.DIMENSION, Set.of("the_end"), 1, 2, 200);
	}

	private static void add(String id, String title, Kind k, Set<String> targets, double amount, int diff, int reward) {
		Quest q = new Quest(id, title, k, targets, amount, diff, reward);
		ALL.add(q);
		BY_ID.put(id, q);
	}

	public static Quest get(String id) { return BY_ID.get(id); }

	public static List<Quest> ofDifficulty(int d) { return ALL.stream().filter(q -> q.difficulty() == d).toList(); }
}
