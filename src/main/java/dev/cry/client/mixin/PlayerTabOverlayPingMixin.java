package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayPingMixin {
	@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
	private void cry$numericPing(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, PlayerInfo info, CallbackInfo ci) {
		var m = ModuleManager.TAB_PING;
		if (!ModuleManager.on(m)) return;
		int ping = info.getLatency();
		String s = ping < 0 ? "?" : String.valueOf(ping);
		int col = 0xFFFFFFFF;
		if (m.colored.get()) col = ping < 0 ? 0xFFAAAAAA : ping < 80 ? 0xFF55FF55 : ping < 150 ? 0xFFAAFF55 : ping < 300 ? 0xFFFFFF55 : 0xFFFF5555;
		var font = Minecraft.getInstance().font;
		g.pose().pushMatrix();
		g.pose().translate(xo + slotWidth - 1, yo + 1.5f);
		g.pose().scale(0.75f, 0.75f);
		g.text(font, s, -font.width(s), 0, col, true);
		g.pose().popMatrix();
		ci.cancel();
	}
}
