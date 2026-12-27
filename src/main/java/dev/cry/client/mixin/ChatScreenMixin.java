package dev.cry.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
	/** Right-click a chat message to copy it. */
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void cry$copyMessage(MouseButtonEvent e, boolean dbl, CallbackInfoReturnable<Boolean> cir) {
		var t = ModuleManager.CHAT;
		if (!ModuleManager.on(t) || !t.copyClick.get() || e.button() != InputConstants.MOUSE_BUTTON_RIGHT) return;
		Minecraft mc = Minecraft.getInstance();
		ChatComponentAccessor chat = (ChatComponentAccessor) mc.gui.hud.getChat();
		double scale = chat.cry$scale();
		int screenH = mc.getWindow().getGuiScaledHeight();
		int chatBottom = Mth.floor((screenH - 40) / scale);
		double spacing = mc.options.chatLineSpacing().get();
		int entryHeight = (int) (9 * (spacing + 1.0));
		double my = e.y() / scale, mx = e.x() / scale - 4;
		if (mx < -4 || mx > chat.cry$width() / scale + 8) return;
		int lineIndex = (int) Math.floor((chatBottom - my) / entryHeight);
		if (lineIndex < 0 || lineIndex >= mc.gui.hud.getChat().getLinesPerPage()) return;
		int idx = lineIndex + chat.cry$scroll();
		if (idx < 0 || idx >= chat.cry$lines().size()) return;
		GuiMessage msg = chat.cry$lines().get(idx).parent();
		String text = msg.content().getString();
		if (!t.copyTimestamp.get()) text = text.replaceFirst("^\\[\\d{1,2}:\\d{2}\\] ", "");
		text = text.replaceFirst(" \\(x\\d+\\)$", "");
		mc.keyboardHandler.setClipboard(text);
		mc.gui.hud.setOverlayMessage(Component.literal("\u00a7aCopied: \u00a7f" + (text.length() > 50 ? text.substring(0, 50) + "..." : text)), false);
		cir.setReturnValue(true);
	}
}
