package dev.cry.client.module.performance;

import com.google.gson.JsonObject;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** Cry Client's own FPS options: a one-click preset + skipping entities you can't really see anyway. */
public class FpsSettings extends Module {
	public final BoolSetting cullEntities = add(new BoolSetting("Hide far mobs", "Don't draw mobs past the distance below (players always show)", true));
	public final NumberSetting entityDistance = add(new NumberSetting("Mob distance", "Blocks", 64, 16, 256, 8)).visibleWhen(cullEntities::get);
	public final BoolSetting cullItems = add(new BoolSetting("Hide far dropped items", "Don't draw dropped items past the distance below", true));
	public final NumberSetting itemDistance = add(new NumberSetting("Item distance", "Blocks", 32, 8, 128, 4)).visibleWhen(cullItems::get);
	public final BoolSetting cullDecor = add(new BoolSetting("Hide far armor stands & frames", "These are expensive on big servers/hubs", true));
	public final NumberSetting decorDistance = add(new NumberSetting("Decor distance", "Blocks", 24, 8, 128, 4)).visibleWhen(cullDecor::get);

	private JsonObject saved = null;

	public FpsSettings() {
		super("FPS Settings", "Cry Client's own FPS boosts. Turn on, then try the FPS preset.", Category.PERFORMANCE);
		setEnabled(true);
		add(new ActionSetting("Apply FPS preset", "Sets Minecraft's video settings for max FPS: no clouds, fast leaves, no shadows, less particles, no biome blend", this::applyPreset));
		add(new ActionSetting("Undo FPS preset", "Puts your video settings back to how they were", this::undoPreset));
	}

	public boolean shouldHide(Entity e, double distSq) {
		if (!isEnabled() || e instanceof Player) return false;
		if (e instanceof ItemEntity) return cullItems.get() && distSq > sq(itemDistance.get());
		if (e instanceof ArmorStand || e instanceof ItemFrame) return cullDecor.get() && distSq > sq(decorDistance.get());
		return cullEntities.get() && distSq > sq(entityDistance.get());
	}

	private static double sq(double d) { return d * d; }

	private void applyPreset() {
		Options o = mc.options;
		if (saved == null) {
			saved = new JsonObject();
			saved.addProperty("clouds", o.cloudStatus().get().name());
			saved.addProperty("biome", o.biomeBlendRadius().get());
			saved.addProperty("shadows", o.entityShadows().get());
			saved.addProperty("particles", o.particles().get().name());
			saved.addProperty("transparency", o.improvedTransparency().get());
			saved.addProperty("leaves", o.cutoutLeaves().get());
			saved.addProperty("fade", o.chunkSectionFadeInTime().get());
			saved.addProperty("weather", o.weatherRadius().get());
		}
		o.cloudStatus().set(CloudStatus.OFF);
		o.biomeBlendRadius().set(0);
		o.entityShadows().set(false);
		o.particles().set(ParticleStatus.DECREASED);
		o.improvedTransparency().set(false);
		o.cutoutLeaves().set(false);
		o.chunkSectionFadeInTime().set(0.0);
		o.weatherRadius().set(Math.min(o.weatherRadius().get(), 5));
		o.save();
		msg("FPS preset applied. 'Undo FPS preset' puts it back.");
	}

	private void undoPreset() {
		if (saved == null) { msg("Nothing to undo."); return; }
		Options o = mc.options;
		try {
			o.cloudStatus().set(CloudStatus.valueOf(saved.get("clouds").getAsString()));
			o.biomeBlendRadius().set(saved.get("biome").getAsInt());
			o.entityShadows().set(saved.get("shadows").getAsBoolean());
			o.particles().set(ParticleStatus.valueOf(saved.get("particles").getAsString()));
			o.improvedTransparency().set(saved.get("transparency").getAsBoolean());
			o.cutoutLeaves().set(saved.get("leaves").getAsBoolean());
			o.chunkSectionFadeInTime().set(saved.get("fade").getAsDouble());
			o.weatherRadius().set(saved.get("weather").getAsInt());
		} catch (Exception ignored) {}
		saved = null;
		o.save();
		msg("Video settings restored.");
	}

	@Override
	public JsonObject save() {
		JsonObject o = super.save();
		if (saved != null) o.add("presetBackup", saved);
		return o;
	}

	@Override
	public void load(JsonObject o) {
		super.load(o);
		if (o.has("presetBackup")) saved = o.getAsJsonObject("presetBackup");
	}

	private void msg(String s) {
		if (mc.player != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("\u00a7b[Cry] \u00a7f" + s));
		else mc.gui.hud.setOverlayMessage(Component.literal(s), false);
	}
}
