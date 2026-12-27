package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public class ModeSetting extends Setting<String> {
	public final List<String> modes;

	public ModeSetting(String name, String desc, String def, String... modes) {
		super(name, desc, def);
		this.modes = List.of(modes);
	}

	public void cycle(int dir) {
		int i = modes.indexOf(value);
		i = Math.floorMod(i + dir, modes.size());
		value = modes.get(i);
	}

	public boolean is(String m) { return value.equals(m); }

	@Override public JsonElement save() { return new JsonPrimitive(value); }
	@Override public void load(JsonElement e) { if (e.isJsonPrimitive() && modes.contains(e.getAsString())) value = e.getAsString(); }
}
