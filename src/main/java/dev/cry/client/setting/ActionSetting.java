package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/** A clickable button inside a module's config. Not saved. */
public class ActionSetting extends Setting<Runnable> {
	public ActionSetting(String name, String desc, Runnable action) { super(name, desc, action); }
	public void run() { value.run(); }
	@Override public JsonElement save() { return JsonNull.INSTANCE; }
	@Override public void load(JsonElement e) {}
}
