package dev.cry.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
	public final double min, max, step;

	public NumberSetting(String name, String desc, double def, double min, double max, double step) {
		super(name, desc, def);
		this.min = min; this.max = max; this.step = step;
	}

	@Override
	public void set(Double v) {
		double c = Math.max(min, Math.min(max, v));
		if (step > 0) c = Math.round(c / step) * step;
		this.value = Math.max(min, Math.min(max, c));
	}

	public int getInt() { return (int) Math.round(value); }
	public float getFloat() { return value.floatValue(); }

	public String display() {
		if (step >= 1) return String.valueOf(getInt());
		if (step >= 0.1) return String.format("%.1f", value);
		return String.format("%.2f", value);
	}

	@Override public JsonElement save() { return new JsonPrimitive(value); }
	@Override public void load(JsonElement e) { if (e.isJsonPrimitive()) set(e.getAsDouble()); }
}
