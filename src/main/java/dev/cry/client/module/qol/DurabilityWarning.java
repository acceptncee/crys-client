package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class DurabilityWarning extends Module {
	public final NumberSetting percent = add(new NumberSetting("Warn below", "Warn when gear drops below this much durability", 10, 1, 50, 1));
	public final BoolSetting sound = add(new BoolSetting("Sound", "Play a sound", true));
	public final BoolSetting title = add(new BoolSetting("Big text", "Show a warning in the middle of the screen", true));
	private final Set<String> warned = new HashSet<>();

	public DurabilityWarning() { super("Durability Warning", "Warns you before your armor or tools break", Category.QOL); setEnabled(true); }

	@Override
	public void onTick() {
		if (mc.player == null) return;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack st = mc.player.getItemBySlot(slot);
			String key = slot.getName();
			if (!st.isDamageableItem()) { warned.remove(key); continue; }
			float left = 1f - (float) st.getDamageValue() / st.getMaxDamage();
			String id = key + ":" + st.getItem();
			if (left * 100f < percent.getFloat()) {
				if (warned.add(id)) {
					String msg = st.getHoverName().getString() + " is almost broken! (" + (st.getMaxDamage() - st.getDamageValue()) + " left)";
					if (title.get()) mc.gui.hud.setOverlayMessage(Component.literal("\u00a7c\u26a0 " + msg), false);
					else mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7c[Cry] " + msg));
					if (sound.get()) mc.player.playSound(SoundEvents.ITEM_BREAK.value(), 0.6f, 1.4f);
				}
			} else {
				warned.remove(id);
			}
		}
	}
}
