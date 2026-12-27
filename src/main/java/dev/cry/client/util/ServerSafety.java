package dev.cry.client.util;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.qol.HypixelSafeMode;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public final class ServerSafety {
	private ServerSafety() {}

	public static boolean onHypixel() {
		var mc = Minecraft.getInstance();
		if (mc.getSingleplayerServer() != null || mc.getConnection() == null) return false;
		var s = mc.getCurrentServer();
		if (s == null || s.ip == null) return false;
		String ip = s.ip.toLowerCase(Locale.ROOT).trim();
		int c = ip.lastIndexOf(':');
		if (c > 0) ip = ip.substring(0, c);
		if (ip.endsWith(".")) ip = ip.substring(0, ip.length() - 1);
		return ip.equals("hypixel.net") || ip.endsWith(".hypixel.net") || ip.equals("hypixel.io") || ip.endsWith(".hypixel.io");
	}

	/** Hypixel Safe Mode is on and we're on Hypixel. */
	public static boolean hypixelSafe() {
		return ModuleManager.on(ModuleManager.get(HypixelSafeMode.class)) && onHypixel();
	}
}
