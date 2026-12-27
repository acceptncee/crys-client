package dev.cry.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.cry.client.setting.*;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public abstract class Module {
	protected static final Minecraft mc = Minecraft.getInstance();

	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	/** Keyboard bind that toggles this module (0 = none). */
	public int bind = 0;
	/** Modules that are pure actions/containers can't be toggled. */
	public boolean toggleable = true;

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	protected <S extends Setting<?>> S add(S s) { settings.add(s); return s; }

	public boolean isEnabled() { return enabled; }

	public void setEnabled(boolean e) {
		if (!toggleable || e == enabled) return;
		enabled = e;
		if (e) onEnable(); else onDisable();
	}

	public void toggle() { setEnabled(!enabled); }

	protected void onEnable() {}
	protected void onDisable() {}
	public void onTick() {}

	public JsonObject save() {
		JsonObject o = new JsonObject();
		o.addProperty("enabled", enabled);
		o.addProperty("bind", bind);
		JsonObject s = new JsonObject();
		for (Setting<?> st : settings) {
			JsonElement e = st.save();
			if (!e.isJsonNull()) s.add(st.name, e);
		}
		o.add("settings", s);
		return o;
	}

	public void load(JsonObject o) {
		if (o.has("settings")) {
			JsonObject s = o.getAsJsonObject("settings");
			for (Setting<?> st : settings) if (s.has(st.name)) st.load(s.get(st.name));
		}
		if (o.has("bind")) bind = o.get("bind").getAsInt();
		if (o.has("enabled")) setEnabled(o.get("enabled").getAsBoolean());
	}
}
