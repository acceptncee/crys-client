package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.BoolSetting;
import dev.cry.client.setting.ModeSetting;
import dev.cry.client.setting.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Floating damage numbers when mobs take damage, SkyBlock style, or as joke terminal commands. Drawn by DamageNumbersRenderer. */
public class DamageNumbers extends Module {
	public final ModeSetting style = add(new ModeSetting("Style", "SkyBlock = numbers with crit stars. Terminal = \"sudo kill zombie\" jokes.", "SkyBlock", "SkyBlock", "Terminal"));
	public final ModeSetting format = add(new ModeSetting("Numbers", "Raw damage or hearts", "Damage", "Damage", "Hearts"));
	public final NumberSetting scale = add(new NumberSetting("Size", "How big the text is", 1.0, 0.5, 2.5, 0.1));
	public final NumberSetting duration = add(new NumberSetting("Duration", "How long each number floats (seconds)", 1.0, 0.4, 3.0, 0.1));
	public final BoolSetting onlyYours = add(new BoolSetting("Only your hits", "Only show damage you dealt (off = any damage nearby)", true));
	public final BoolSetting players = add(new BoolSetting("On players", "Also show numbers on other players", true));

	public record Pop(Vec3 pos, String text, float amount, boolean crit, long born, float drift) {}
	public final List<Pop> pops = new ArrayList<>();

	private final Map<Integer, Float> lastHealth = new HashMap<>();
	private final Random rng = new Random();
	private int lastTargetId = -1;
	private long lastTargetTime;
	private boolean lastCrit;

	private static final String[] CMDS = {
		"sudo kill %s", "sudo kill -9 %s", "rm -rf /%s", "sudo apt remove %s", "kill %s", "pkill %s",
		"sudo systemctl stop %s", "%s.exe has stopped", "chmod 000 %s", "sudo deluser %s"
	};

	public DamageNumbers() { super("Damage Numbers", "Floating damage numbers when you hit things", Category.RENDER); }

	/** Called from the attack hook so we know which mob was ours and whether it was a crit. */
	public void onAttack(Entity e) {
		var p = mc.player;
		if (p == null) return;
		lastTargetId = e.getId();
		lastTargetTime = System.currentTimeMillis();
		lastCrit = p.fallDistance > 0 && !p.onGround() && !p.onClimbable() && !p.isInWater() && !p.isPassenger() && p.getAttackStrengthScale(0.5f) > 0.9f;
	}

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null) { lastHealth.clear(); pops.clear(); return; }
		long now = System.currentTimeMillis();
		Map<Integer, Float> seen = new HashMap<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof LivingEntity le) || e == mc.player) continue;
			if (!players.get() && e instanceof net.minecraft.world.entity.player.Player) continue;
			if (e.distanceToSqr(mc.player) > 48 * 48) continue;
			float hp = le.getHealth();
			Float before = lastHealth.get(e.getId());
			seen.put(e.getId(), hp);
			if (before == null || hp >= before - 0.01f) continue;
			boolean ours = e.getId() == lastTargetId && now - lastTargetTime < 1000;
			if (onlyYours.get() && !ours) continue;
			float dmg = before - hp;
			boolean crit = ours && lastCrit;
			Vec3 at = e.position().add((rng.nextDouble() - 0.5) * 0.8, e.getBbHeight() * 0.75 + rng.nextDouble() * 0.3, (rng.nextDouble() - 0.5) * 0.8);
			pops.add(new Pop(at, text(e, dmg, crit), dmg, crit, now, (rng.nextFloat() - 0.5f) * 0.6f));
		}
		lastHealth.clear();
		lastHealth.putAll(seen);
		long life = (long) (duration.get() * 1000);
		pops.removeIf(p -> now - p.born() > life);
		while (pops.size() > 60) pops.remove(0);
	}

	private String number(float dmg) {
		float v = format.is("Hearts") ? dmg / 2f : dmg;
		String s = v == Math.round(v) ? String.valueOf(Math.round(v)) : String.format("%.1f", v);
		return format.is("Hearts") ? s + "\u2764" : s;
	}

	private String text(Entity e, float dmg, boolean crit) {
		if (style.is("Terminal")) {
			String mob = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
			String cmd = String.format(CMDS[rng.nextInt(CMDS.length)], mob);
			return "$ " + cmd + "  -" + number(dmg) + (crit ? " [CRIT]" : "");
		}
		return crit ? "\u2727" + number(dmg) + "\u2727" : number(dmg);
	}
}
