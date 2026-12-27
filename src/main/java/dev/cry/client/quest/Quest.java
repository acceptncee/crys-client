package dev.cry.client.quest;

import java.util.Set;

/** One quest in the pool. */
public record Quest(String id, String title, Kind kind, Set<String> targets, double amount, int difficulty, int reward) {
	public enum Kind {
		MINE,      // break blocks whose id is in targets (or tag:logs)
		KILL,      // kill entities whose type is in targets
		RIDE,      // travel N blocks while riding a target entity type
		TRAVEL,    // walk/sprint/swim N blocks (targets: walk, sprint, swim)
		EAT,       // finish eating N foods
		SLEEP,     // sleep in a bed
		PLACE,     // place N blocks
		FISH,      // catch N fish
		DIMENSION, // visit a dimension (targets: the_nether, the_end)
		DEPTH,     // reach below a Y level (amount = Y)
		JUMP,      // jump N times
		COLLECT    // pick up N of an item (targets = item ids)
	}

	public static String difficultyName(int d) { return d == 0 ? "Easy" : d == 1 ? "Medium" : "Hard"; }
}
