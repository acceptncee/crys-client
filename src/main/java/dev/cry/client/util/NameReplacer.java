package dev.cry.client.util;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.qol.Nickname;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/** Swaps your real username for your nickname inside chat components, keeping colors/click events. */
public final class NameReplacer {
	private NameReplacer() {}

	public static Component replace(Component in) {
		Nickname n = ModuleManager.NICKNAME;
		if (!ModuleManager.on(n)) return in;
		String real = n.realName();
		String nick = n.nick.get();
		if (real == null || real.isEmpty() || nick.isEmpty() || real.equals(nick)) return in;
		if (!in.getString().contains(real)) return in;
		MutableComponent out = Component.empty();
		in.visit((Style style, String text) -> {
			out.append(Component.literal(text.replace(real, nick)).withStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

}
