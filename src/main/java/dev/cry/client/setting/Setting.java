package dev.cry.client.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
	public final String name;
	public final String description;
	protected T value;
	public final T defaultValue;
	private BooleanSupplier visible = () -> true;

	protected Setting(String name, String description, T defaultValue) {
		this.name = name;
		this.description = description;
		this.value = defaultValue;
		this.defaultValue = defaultValue;
	}

	public T get() { return value; }
	public void set(T v) { this.value = v; }
	public void reset() { set(defaultValue); }

	@SuppressWarnings("unchecked")
	public <S extends Setting<T>> S visibleWhen(BooleanSupplier s) { this.visible = s; return (S) this; }
	public boolean isVisible() { return visible.getAsBoolean(); }

	public abstract JsonElement save();
	public abstract void load(JsonElement e);
}
