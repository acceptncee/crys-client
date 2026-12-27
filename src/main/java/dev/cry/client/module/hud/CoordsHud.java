package dev.cry.client.module.hud;

import dev.cry.client.setting.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public class CoordsHud extends HudModule {
	public final BoolSetting direction = add(new BoolSetting("Direction", "Show which way you're facing", true));
	public final BoolSetting biome = add(new BoolSetting("Biome", "Show the biome you're in", true));
	public final BoolSetting nether = add(new BoolSetting("Nether coords", "Show matching Nether/Overworld coords", false));

	public CoordsHud() { super("Coordinates", "XYZ, facing direction and biome", 0.005f, 0.125f); leftStack = true; setEnabled(true); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		java.util.List<String[]> lines = new java.util.ArrayList<>();
		if (mc.player == null) {
			lines.add(new String[] { "XYZ: ", "0, 64, 0" });
			if (direction.get()) lines.add(new String[] { "Facing: ", "North (-Z)" });
			if (biome.get()) lines.add(new String[] { "Biome: ", "Plains" });
		} else {
			BlockPos p = mc.player.blockPosition();
			lines.add(new String[] { "XYZ: ", p.getX() + ", " + p.getY() + ", " + p.getZ() });
			if (nether.get() && mc.level != null) {
				boolean inNether = mc.level.dimension() == Level.NETHER;
				double f = inNether ? 8 : 0.125;
				lines.add(new String[] { inNether ? "Overworld: " : "Nether: ", (int) Math.floor(mc.player.getX() * f) + ", " + (int) Math.floor(mc.player.getZ() * f) });
			}
			if (direction.get()) {
				var d = mc.player.getDirection();
				String axis = switch (d) { case NORTH -> "-Z"; case SOUTH -> "+Z"; case EAST -> "+X"; case WEST -> "-X"; default -> ""; };
				String n = d.getName();
				lines.add(new String[] { "Facing: ", Character.toUpperCase(n.charAt(0)) + n.substring(1) + " (" + axis + ")" });
			}
			if (biome.get() && mc.level != null) {
				String b = mc.level.getBiome(p).unwrapKey().map(k -> k.identifier().getPath()).orElse("unknown");
				lines.add(new String[] { "Biome: ", pretty(b) });
			}
		}
		width = 0;
		for (String[] l : lines) width = Math.max(width, tw(l[0] + l[1]));
		height = lines.size() * 10 - 1;
		bg(g);
		int yy = 0;
		for (String[] l : lines) { labeled(g, l[0], l[1], 0, yy); yy += 10; }
	}

	private static String pretty(String id) {
		StringBuilder sb = new StringBuilder();
		for (String w : id.split("_")) if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
		return sb.toString().trim();
	}
}
