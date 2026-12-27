package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String name, String desc, boolean def) { super(name, desc, def); }
	public void toggle() { set(!get()); }
	@Override public JsonElement save() { return new JsonPrimitive(value); }
	@Override public void load(JsonElement e) { if (e.isJsonPrimitive()) value = e.getAsBoolean(); }
}
