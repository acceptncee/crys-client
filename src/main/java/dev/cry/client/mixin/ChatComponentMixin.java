package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.qol.ChatTweaks;
import dev.cry.client.util.NameReplacer;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
	@Shadow @Final private List<GuiMessage> allMessages;
	@Shadow @Final private List<GuiMessage.Line> trimmedMessages;

	@Unique private String cry$lastText = null;
	@Unique private int cry$repeat = 1;

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component cry$modifyMessage(Component contents) {
		Component c = ModuleManager.on(ModuleManager.NICKNAME) && ModuleManager.NICKNAME.chat.get() ? NameReplacer.replace(contents) : contents;
		ChatTweaks t = ModuleManager.CHAT;
		if (!ModuleManager.on(t)) return c;

		// Spam stacking: remove the previous identical message and add a counter
		String plain = c.getString();
		if (t.stack.get() && !plain.isBlank()) {
			if (plain.equals(cry$lastText) && !allMessages.isEmpty()) {
				GuiMessage last = allMessages.get(0);
				allMessages.remove(0);
				trimmedMessages.removeIf(line -> line.parent() == last);
				cry$repeat++;
			} else {
				cry$repeat = 1;
			}
			cry$lastText = plain;
		}

		MutableComponent out = Component.empty();
		if (t.timestamps.get()) {
			String time = LocalTime.now().format(DateTimeFormatter.ofPattern(t.timeFormat.is("12h") ? "h:mm" : "HH:mm"));
			out.append(Component.literal("[" + time + "] ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(t.timeColor.color() & 0xFFFFFF))));
		}
		out.append(c);
		if (cry$repeat > 1) out.append(Component.literal(" (x" + cry$repeat + ")").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xAAAAAA))));
		return out;
	}

	@ModifyConstant(method = { "addMessageToDisplayQueue", "addMessageToQueue" }, constant = @Constant(intValue = 100))
	private int cry$history(int original) {
		return ModuleManager.on(ModuleManager.CHAT) ? ModuleManager.CHAT.history.getInt() : original;
	}
}
