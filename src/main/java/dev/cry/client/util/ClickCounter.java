package dev.cry.client.util;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;

/** Counts clicks by watching the attack/use keys each frame. */
public final class ClickCounter {
	private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
	private static boolean lastL, lastR;

	private ClickCounter() {}

	public static void update() {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
		if (mc.gui.screen() == null) {
			if (l && !lastL) left.add(now);
			if (r && !lastR) right.add(now);
		}
		lastL = l; lastR = r;
		while (!left.isEmpty() && now - left.peekFirst() > 1000) left.pollFirst();
		while (!right.isEmpty() && now - right.peekFirst() > 1000) right.pollFirst();
	}

	public static int leftCps() { return left.size(); }
	public static int rightCps() { return right.size(); }
}
