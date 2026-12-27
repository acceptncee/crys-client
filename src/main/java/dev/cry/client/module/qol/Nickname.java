package dev.cry.client.module.qol;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class Nickname extends Module {
	public final TextSetting nick = add(new TextSetting("Nickname", "Name shown instead of yours (only you see it)", "Cry", 32));
	public final BoolSetting chat = add(new BoolSetting("In chat", "Replace your name in chat", true));
	public final BoolSetting nametag = add(new BoolSetting("Nametag", "Your nametag in 3rd person", true));
	public final BoolSetting tab = add(new BoolSetting("Tab list", "Your name in the player list", true));
	public Nickname() { super("Nickname", "Show a different name for yourself, only on your screen", Category.QOL); }

	public String realName() { return mc.getUser() == null ? null : mc.getUser().getName(); }
}
