package dev.cry.client.module.hud;

import dev.cry.client.setting.*;
import dev.cry.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorHud extends HudModule {
	public final ModeSetting layout = add(new ModeSetting("Layout", "Stack up/down or side by side", "Vertical", "Vertical", "Horizontal"));
	public final ModeSetting durability = add(new ModeSetting("Durability", "How durability is shown", "Number", "Number", "Percent", "Number/Max", "Bar", "None"));
	public final BoolSetting colorByDurability = add(new BoolSetting("Color by damage", "Green when fine, red when almost broken", true));
	public final BoolSetting mainHand = add(new BoolSetting("Main hand", "Show held item", true));
	public final BoolSetting offHand = add(new BoolSetting("Off hand", "Show off-hand item", true));
	public final BoolSetting reverse = add(new BoolSetting("Boots first", "Flip the order", false));

	public ArmorHud() { super("Armor", "Your armor and its durability", 0.005f, 0.72f); setEnabled(true); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) {
		return new int[] { sw / 2 + 98, sh - h - 2 };
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		List<ItemStack> items = new ArrayList<>();
		if (mc.player != null) {
			for (EquipmentSlot s : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
				ItemStack st = mc.player.getItemBySlot(s);
				if (!st.isEmpty()) items.add(st);
			}
			if (mainHand.get() && !mc.player.getMainHandItem().isEmpty()) items.add(mc.player.getMainHandItem());
			if (offHand.get() && !mc.player.getOffhandItem().isEmpty()) items.add(mc.player.getOffhandItem());
		}
		if (items.isEmpty() && editing) {
			ItemStack h = new ItemStack(Items.DIAMOND_HELMET), c = new ItemStack(Items.DIAMOND_CHESTPLATE),
				l = new ItemStack(Items.DIAMOND_LEGGINGS), b = new ItemStack(Items.DIAMOND_BOOTS);
			c.setDamageValue(c.getMaxDamage() / 3);
			l.setDamageValue(l.getMaxDamage() * 3 / 4);
			items.add(h); items.add(c); items.add(l); items.add(b);
		}
		if (reverse.get()) java.util.Collections.reverse(items);

		boolean vertical = layout.is("Vertical");
		// measure
		int maxText = 0;
		for (ItemStack st : items) maxText = Math.max(maxText, tw(label(st)));
		int cell = vertical ? 17 : Math.max(18, maxText + 2);
		if (vertical) { width = items.isEmpty() ? 16 : 18 + maxText; height = Math.max(16, items.size() * cell - 1); }
		else { width = Math.max(16, items.size() * cell); height = durability.is("None") ? 16 : (durability.is("Bar") ? 19 : 26); }
		if (items.isEmpty()) return;
		bg(g);

		int i = 0;
		for (ItemStack st : items) {
			int ix = vertical ? 0 : i * cell + (cell - 16) / 2;
			int iy = vertical ? i * cell : 0;
			g.item(st, ix, iy);
			g.itemDecorations(mc.font, st, ix, iy, st.isDamageableItem() ? "" : null);
			String lbl = label(st);
			int col = textCol();
			if (st.isDamageableItem() && colorByDurability.get()) col = ColorUtil.durability(1f - (float) st.getDamageValue() / st.getMaxDamage());
			if (durability.is("Bar") && st.isDamageableItem()) {
				float f = 1f - (float) st.getDamageValue() / st.getMaxDamage();
				int bx = vertical ? 18 : ix, by = vertical ? iy + 7 : 17, bw = vertical ? 30 : 16;
				g.fill(bx, by, bx + bw, by + 2, 0xFF000000);
				g.fill(bx, by, bx + Math.round(bw * f), by + 2, ColorUtil.durability(f));
				if (vertical) width = Math.max(width, 48);
			} else if (!lbl.isEmpty()) {
				if (vertical) text(g, lbl, 18, iy + 4, col);
				else text(g, lbl, i * cell + (cell - tw(lbl)) / 2, 17, col);
			}
			i++;
		}
	}

	private String label(ItemStack st) {
		if (!st.isDamageableItem()) return st.getCount() > 1 ? String.valueOf(countAll(st)) : "";
		int left = st.getMaxDamage() - st.getDamageValue();
		return switch (durability.get()) {
			case "Percent" -> Math.round(100f * left / st.getMaxDamage()) + "%";
			case "Number/Max" -> left + "/" + st.getMaxDamage();
			case "Bar", "None" -> "";
			default -> String.valueOf(left);
		};
	}

	private int countAll(ItemStack st) {
		if (mc.player == null) return st.getCount();
		int c = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (ItemStack.isSameItemSameComponents(s, st)) c += s.getCount();
		}
		return Math.max(c, st.getCount());
	}
}
