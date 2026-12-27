package dev.cry.client.module.hud;

import dev.cry.client.setting.BoolSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.*;

public class ArrowHud extends HudModule {
	public final BoolSetting onlyBow = add(new BoolSetting("Only with bow", "Only show while holding a bow or crossbow", true));
	public ArrowHud() { super("Arrow Count", "How many arrows you have", 0.47f, 0.62f); }

	@Override
	public int[] autoPos(int sw, int sh, int w, int h) {
		return new int[] { sw / 2 + 8, sh / 2 + 8 };
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editing) {
		int count = editing ? 64 : 0;
		boolean holding = false;
		if (mc.player != null) {
			Item main = mc.player.getMainHandItem().getItem(), off = mc.player.getOffhandItem().getItem();
			holding = main instanceof ProjectileWeaponItem || off instanceof ProjectileWeaponItem;
			var inv = mc.player.getInventory();
			count = 0;
			for (int i = 0; i < inv.getContainerSize(); i++) {
				ItemStack s = inv.getItem(i);
				if (s.getItem() instanceof ArrowItem) count += s.getCount();
			}
		}
		width = 18 + tw(String.valueOf(count));
		height = 16;
		if (!editing && onlyBow.get() && !holding) return;
		bg(g);
		g.item(new ItemStack(Items.ARROW), 0, 0);
		text(g, String.valueOf(count), 18, 4, count == 0 ? 0xFFFF5555 : textCol());
	}
}
