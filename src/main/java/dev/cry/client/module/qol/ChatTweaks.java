package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class ChatTweaks extends Module {
	public final BoolSetting timestamps = add(new BoolSetting("Timestamps", "Show the time before messages", true));
	public final ModeSetting timeFormat = add(new ModeSetting("Time format", "12 or 24 hour", "12h", "12h", "24h"));
	public final ColorSetting timeColor = add(new ColorSetting("Time color", "Timestamp color", 0xFF808080));
	public final BoolSetting stack = add(new BoolSetting("Stack spam", "Turn repeated messages into one with (x2)", true));
	public final NumberSetting history = add(new NumberSetting("History", "How many messages chat keeps", 500, 100, 2000, 50));
	public final BoolSetting copyClick = add(new BoolSetting("Right-click to copy", "Right-click a message while chat is open to copy it", true));
	public final BoolSetting copyTimestamp = add(new BoolSetting("Copy with time", "Keep the [time] when copying", false)).visibleWhen(copyClick::get);
	public ChatTweaks() { super("Chat Tweaks", "Timestamps, spam stacking, longer history, right-click to copy", Category.CHAT); setEnabled(true); }
}
