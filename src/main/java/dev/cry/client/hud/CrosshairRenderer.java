package dev.cry.client.hud;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.Crosshair;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.GameType;

public final class CrosshairRenderer {
	private static final Identifier IND_FULL = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_full");
	private static final Identifier IND_BG = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
	private static final Identifier IND_PROGRESS = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");

	private CrosshairRenderer() {}

	public static void render(GuiGraphicsExtractor g, HudElement vanilla, DeltaTracker d) {
		Minecraft mc = Minecraft.getInstance();
		Crosshair c = ModuleManager.CROSSHAIR;
		if (mc.player == null || mc.gameMode == null) return;
		if (!mc.options.getCameraType().isFirstPerson() && !c.thirdPerson.get()) return;
		if (mc.gameMode.getPlayerMode() == GameType.SPECTATOR) { vanilla.extractRenderState(g, d); return; }
		g.nextStratum();

		boolean onTarget = mc.crosshairPickEntity instanceof LivingEntity;
		int col = c.targetColor.get() && onTarget ? c.targetCol.color() : c.color.color();

		// draw in real screen pixels so thickness 1 is truly 1px
		float scale = mc.getWindow().getGuiScale();
		int realW = mc.getWindow().getWidth(), realH = mc.getWindow().getHeight();
		g.pose().pushMatrix();
		g.pose().scale(1f / scale, 1f / scale);
		draw(g, c, realW / 2, realH / 2, col);
		g.pose().popMatrix();

		if (c.attackIndicator.get()) attackIndicator(g, mc);
	}

	/** cx, cy = the center pixel. Everything is symmetric around it. */
	public static void draw(GuiGraphicsExtractor g, Crosshair c, int cx, int cy, int col) {
		int len = c.size.getInt(), gap = c.gap.getInt(), t = c.thickness.getInt();
		int ow = c.outline.get() ? c.outlineWidth.getInt() : 0;
		boolean invert = c.blend.is("Invert");
		// centered band of thickness t around the center pixel: [c - t/2, c - t/2 + t)
		int a = -(t / 2), b = a + t;
		// for odd/even symmetry, the center "pixel" spans [0,1); arms start after the gap on each side
		String style = c.style.get();

		if (style.equals("Dot")) { rect(g, cx + a, cy + a, cx + b, cy + b, col, ow, invert); return; }
		if (style.equals("Circle")) {
			int r = gap + len;
			int steps = Math.max(24, r * 6);
			for (int i = 0; i < steps; i++) {
				double rad = Math.PI * 2 * i / steps;
				int px = cx + (int) Math.round(Math.cos(rad) * r), py = cy + (int) Math.round(Math.sin(rad) * r);
				rect(g, px + a, py + a, px + b, py + b, col, 0, invert);
			}
			return;
		}
		// left / right
		rect(g, cx + a - gap - len, cy + a, cx + a - gap, cy + b, col, ow, invert);
		rect(g, cx + b + gap, cy + a, cx + b + gap + len, cy + b, col, ow, invert);
		// down / up
		rect(g, cx + a, cy + b + gap, cx + b, cy + b + gap + len, col, ow, invert);
		if (!style.equals("T")) rect(g, cx + a, cy + a - gap - len, cx + b, cy + a - gap, col, ow, invert);
		if (style.equals("Cross + Dot")) rect(g, cx + a, cy + a, cx + b, cy + b, col, ow, invert);
	}

	private static void rect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col, int outline, boolean invert) {
		if (outline > 0) g.fill(x0 - outline, y0 - outline, x1 + outline, y1 + outline, 0xFF000000);
		if (invert) g.fill(RenderPipelines.CROSSHAIR, x0, y0, x1, y1, col);
		else g.fill(x0, y0, x1, y1, col);
	}

	/** Same as vanilla's crosshair attack indicator. */
	private static void attackIndicator(GuiGraphicsExtractor g, Minecraft mc) {
		if (mc.options.attackIndicator().get() != AttackIndicatorStatus.CROSSHAIR) return;
		float strength = mc.player.getAttackStrengthScale(0.0F);
		boolean full = false;
		if (mc.crosshairPickEntity instanceof LivingEntity && strength >= 1.0F) {
			full = mc.player.getCurrentItemAttackStrengthDelay() > 5.0F && mc.crosshairPickEntity.isAlive();
			AttackRange range = mc.player.getActiveItem().get(DataComponents.ATTACK_RANGE);
			full &= range == null || (mc.hitResult != null && range.isInRange(mc.player, mc.hitResult.getLocation()));
		}
		int y = g.guiHeight() / 2 - 7 + 16;
		int x = g.guiWidth() / 2 - 8;
		if (full) {
			g.blitSprite(RenderPipelines.CROSSHAIR, IND_FULL, x, y, 16, 16);
		} else if (strength < 1.0F) {
			int progress = (int) (strength * 17.0F);
			g.blitSprite(RenderPipelines.CROSSHAIR, IND_BG, x, y, 16, 4);
			g.blitSprite(RenderPipelines.CROSSHAIR, IND_PROGRESS, 16, 4, 0, 0, x, y, progress, 4);
		}
	}
}
