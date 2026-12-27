package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;

/** A keyboard key (SDL scancode as used by Minecraft 26.x). 0 = none. */
public class KeySetting extends Setting<Integer> {
	public KeySetting(String name, String desc, int def) { super(name, desc, def); }

	public String keyName() {
		if (value == null || value <= 0) return "None";
		return InputConstants.Type.KEYBOARD.getOrCreate(value).getDisplayName().getString();
	}

	@Override public JsonElement save() { return new JsonPrimitive(value); }
	@Override public void load(JsonElement e) { if (e.isJsonPrimitive()) value = e.getAsInt(); }
}
