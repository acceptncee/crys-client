package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class TextSetting extends Setting<String> {
	public final int maxLength;
	public TextSetting(String name, String desc, String def, int maxLength) { super(name, desc, def); this.maxLength = maxLength; }
	@Override public JsonElement save() { return new JsonPrimitive(value); }
	@Override public void load(JsonElement e) { if (e.isJsonPrimitive()) value = e.getAsString(); }
}
