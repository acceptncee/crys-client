package dev.cry.client.module.hud;

import dev.cry.client.setting.BoolSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

public class PotionHud extends HudModule {
	public final BoolSetting icons = add(new BoolSetting("Icons", "Show effect icons", true));
	public final BoolSetting hideVanilla = add(new BoolSetting("Hide vanilla icons", "Hide the normal effect icons in the top-right", true));
	public final BoolSetting effectColor = add(new BoolSetting("Effect colors", "Color names by effect", true));

	public PotionHud() { super("Potion Effects", "Active effects with time left", 0.005f, 0.40f); leftStack = true; setEnabled(true); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		List<MobEffectInstance> list = new ArrayList<>();
		if (mc.player != null) list.addAll(mc.player.getActiveEffects());
		if (list.isEmpty() && editing) {
			list.add(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 20 * 95, 1));
			list.add(new MobEffectInstance(net.minecraft.world.effect.MobEffects.STRENGTH, 20 * 30, 0));
		}
		float tickrate = mc.level != null ? mc.level.tickRateManager().tickrate() : 20f;
		int rowH = icons.get() ? 20 : 10;
		width = 0;
		List<String[]> texts = new ArrayList<>();
		for (MobEffectInstance e : list) {
			String n = e.getEffect().value().getDisplayName().getString();
			if (e.getAmplifier() > 0) n += " " + Component.translatable("enchantment.level." + (e.getAmplifier() + 1)).getString();
			String t = MobEffectUtil.formatDuration(e, 1f, tickrate).getString();
			texts.add(new String[] { n, t });
			width = Math.max(width, (icons.get() ? 20 : 0) + Math.max(tw(n), tw(t) + (icons.get() ? 0 : tw(n) + 4)));
		}
		if (!icons.get()) { width = 0; for (String[] t : texts) width = Math.max(width, tw(t[0] + " " + t[1])); }
		height = Math.max(9, list.size() * rowH - 1);
		if (list.isEmpty()) { width = 60; return; }
		bg(g);
		int y = 0;
		for (int i = 0; i < list.size(); i++) {
			MobEffectInstance e = list.get(i);
			String[] t = texts.get(i);
			int col = effectColor.get() ? (0xFF000000 | e.getEffect().value().getColor()) : textCol();
			if (icons.get()) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(e.getEffect()), 0, y, 18, 18);
				text(g, t[0], 20, y, col);
				text(g, t[1], 20, y + 10, labelCol());
			} else {
				int w = text(g, t[0] + " ", 0, y, col);
				text(g, t[1], w, y, labelCol());
			}
			y += rowH;
		}
	}
}
