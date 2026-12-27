package dev.cry.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.config.ConfigManager;
import dev.cry.client.gui.ClickGuiScreen;
import dev.cry.client.hud.HudManager;
import dev.cry.client.module.Module;
import dev.cry.client.module.hud.PlaytimeHud;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CryClient implements ClientModInitializer {
	public static final String ID = "cryclient";
	public static final String NAME = "Cry Client";
	public static final String VERSION = "1.8.2";
	public static final Logger LOGGER = LoggerFactory.getLogger(NAME);

	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
	public static KeyMapping OPEN_GUI;
	public static KeyMapping ZOOM_KEY;
	public static KeyMapping ADD_WAYPOINT;
	public static KeyMapping WAYPOINTS;
	public static KeyMapping SCREENSHOTS;
	public static KeyMapping HUB;
	public static KeyMapping EMOTE_WHEEL;

	private static final Map<Module, Boolean> lastBindState = new HashMap<>();

	@Override
	public void onInitializeClient() {
		ModuleManager.init();
		ConfigManager.load();

		OPEN_GUI = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.open_gui", InputConstants.KEY_DELETE, CATEGORY));
		ZOOM_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.zoom", InputConstants.KEY_C, CATEGORY));
		ADD_WAYPOINT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.add_waypoint", InputConstants.KEY_B, CATEGORY));
		WAYPOINTS = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.waypoints", InputConstants.KEY_J, CATEGORY));
		SCREENSHOTS = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.screenshots", InputConstants.KEY_K, CATEGORY));
		HUB = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.hub", InputConstants.KEY_H, CATEGORY));
		EMOTE_WHEEL = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.cryclient.emotes", InputConstants.KEY_V, CATEGORY));
		dev.cry.client.progress.Progress.load();
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> ar)
				helper.register(new dev.cry.client.cosmetics.HatLayer((net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState, net.minecraft.client.model.player.PlayerModel>) (Object) ar));
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath(ID, "notifications"), dev.cry.client.hub.Notifications::render);

		HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(ID, "low_health"), dev.cry.client.hud.LowHealthRenderer::render);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(ID, "waypoints"), dev.cry.client.waypoint.WaypointRenderer::render);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(ID, "damage_numbers"), dev.cry.client.module.render.DamageNumbersRenderer::render);
		HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES, Identifier.fromNamespaceAndPath(ID, "hud"), HudManager::render);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, d) -> {
			if (ModuleManager.on(ModuleManager.CROSSHAIR)) dev.cry.client.hud.CrosshairRenderer.render(g, vanilla, d);
			else vanilla.extractRenderState(g, d);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, vanilla -> (g, d) -> {
			if (ModuleManager.on(ModuleManager.SCOREBOARD) && ModuleManager.SCOREBOARD.hide.get()) return;
			vanilla.extractRenderState(g, d);
		});

		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, vanilla -> (g, d) -> {
			var ph = ModuleManager.get(dev.cry.client.module.hud.PotionHud.class);
			if (ModuleManager.on(ph) && ph.hideVanilla.get()) return;
			vanilla.extractRenderState(g, d);
		});

		ClientTickEvents.END_CLIENT_TICK.register(CryClient::tick);
		ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> {
			PlaytimeHud.sessionStart = System.currentTimeMillis();
			if (mc.getCurrentServer() != null) dev.cry.client.module.qol.AutoReconnect.lastServer = mc.getCurrentServer();
			dev.cry.client.module.qol.AutoReconnect.triesInRow = 0;
			dev.cry.client.progress.Progress.onJoin();
		});
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> ConfigManager.save());
		// auto reconnect: button + countdown on the disconnect screen
		// switch on the vanilla title screen to go back to the Cry menu
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
			if (!ModuleManager.on(ModuleManager.get(dev.cry.client.module.client.MainMenu.class))) return;
			int[] box = { 4, h - 26, 4 + 22 + dev.cry.client.util.Txt.mw("Vanilla menu"), h - 14 };
			ScreenEvents.afterExtract(screen).register((s2, g, mx, my, d) -> dev.cry.client.menu.CryTitleScreen.menuToggle(g, box[0], box[1] + 2, mx, my, true));
			ScreenMouseEvents.allowMouseClick(screen).register((s2, e) -> {
				if (e.x() >= box[0] && e.x() < box[2] && e.y() >= box[1] && e.y() < box[3]) {
					dev.cry.client.menu.CryTitleScreen.setVanilla(false);
					return false;
				}
				return true;
			});
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen)) return;
			var ar = ModuleManager.get(dev.cry.client.module.qol.AutoReconnect.class);
			var last = dev.cry.client.module.qol.AutoReconnect.lastServer;
			if (!ModuleManager.on(ar) || last == null) return;
			net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(
				net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("Reconnect to " + last.ip), b -> {
					dev.cry.client.module.qol.AutoReconnect.triesInRow = 0;
					dev.cry.client.module.qol.AutoReconnect.reconnect();
				}).bounds(w / 2 - 100, h - 52, 200, 20).build());
			final long start = System.currentTimeMillis();
			final boolean autoOk = ar.auto.get() && dev.cry.client.module.qol.AutoReconnect.triesInRow < ar.attempts.getInt();
			ScreenEvents.afterExtract(screen).register((s2, g, mx, my, d) -> {
				if (!autoOk) return;
				long left = ar.delay.getInt() * 1000L - (System.currentTimeMillis() - start);
				String txt = "Reconnecting in " + Math.max(0, (left + 999) / 1000) + "s...";
				g.text(mc.font, txt, w / 2 - mc.font.width(txt) / 2, h - 64, 0xFFFFFF55, true);
			});
			ScreenEvents.afterTick(screen).register(s2 -> {
				if (autoOk && System.currentTimeMillis() - start >= ar.delay.getInt() * 1000L && mc.gui.screen() == s2) {
					dev.cry.client.module.qol.AutoReconnect.triesInRow++;
					dev.cry.client.module.qol.AutoReconnect.reconnect();
				}
			});
		});
		// death waypoint
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
				var wp = ModuleManager.get(dev.cry.client.module.world.Waypoints.class);
				if (ModuleManager.on(wp) && wp.death.get()) dev.cry.client.waypoint.WaypointManager.addDeath(mc.player.blockPosition());
			}
		});
		// reach + combo
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				Minecraft mc = Minecraft.getInstance();
				if (mc.hitResult != null) dev.cry.client.module.hud.ReachHud.lastReach = player.getEyePosition().distanceTo(mc.hitResult.getLocation());
				dev.cry.client.module.hud.ReachHud.lastHit = System.currentTimeMillis();
				if (entity instanceof net.minecraft.world.entity.LivingEntity le && le.hurtTime == 0) dev.cry.client.module.hud.ComboHud.combo++;
				dev.cry.client.module.hud.ComboHud.lastHit = System.currentTimeMillis();
				dev.cry.client.quest.QuestManager.onAttack(entity);
				var dn = ModuleManager.get(dev.cry.client.module.render.DamageNumbers.class);
				if (ModuleManager.on(dn)) dn.onAttack(entity);
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { ConfigManager.save(); dev.cry.client.progress.Progress.save(); });

		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof TitleScreen) {
				ScreenEvents.afterExtract(screen).register((s, g, mx, my, d) -> {
					String t = NAME + " v" + VERSION;
					g.text(mc.font, t, 4, 4, 0xFFB9A8FF, true);
					g.text(mc.font, "Press Delete in-game for the menu", 4, 14, 0xFF9A9AA8, true);
				});
			}
		});

		LOGGER.info("{} loaded with {} modules", NAME, ModuleManager.all().size());
	}

	private static void tick(Minecraft mc) {
		while (OPEN_GUI.consumeClick()) {
			if (mc.gui.screen() == null) mc.gui.setScreen(ClickGuiScreen.withIntro(null));
		}
		while (ADD_WAYPOINT.consumeClick()) {
			var w = dev.cry.client.waypoint.WaypointManager.addHere(null);
			if (w != null) dev.cry.client.waypoint.WaypointRenderer.toast("Added waypoint \u00a7e" + w.name + "\u00a7f at " + w.x + ", " + w.y + ", " + w.z + " (press J to manage)");
		}
		dev.cry.client.util.FilePicker.poll();
		while (SCREENSHOTS.consumeClick()) {
			if (mc.gui.screen() == null) mc.gui.setScreen(new dev.cry.client.screenshot.ScreenshotScreen(null));
		}
		while (HUB.consumeClick()) {
			if (mc.gui.screen() == null) mc.gui.setScreen(new dev.cry.client.hub.CryHubScreen(null));
		}
		while (EMOTE_WHEEL.consumeClick()) {
			if (mc.gui.screen() == null && mc.player != null) mc.gui.setScreen(new dev.cry.client.hub.EmoteWheelScreen());
		}
		dev.cry.client.quest.QuestManager.tick();
		dev.cry.client.cosmetics.Emotes.tick();
		dev.cry.client.progress.Progress.tick();
		while (WAYPOINTS.consumeClick()) {
			if (mc.gui.screen() == null) mc.gui.setScreen(new dev.cry.client.waypoint.WaypointScreen(null));
		}

		// Module keybinds (only while playing, not in menus/chat)
		if (mc.gui.screen() == null && mc.player != null) {
			for (Module m : ModuleManager.all()) {
				if (m.bind <= 0) continue;
				boolean down = InputConstants.isKeyDown(m.bind);
				boolean was = lastBindState.getOrDefault(m, false);
				if (down && !was) m.toggle();
				lastBindState.put(m, down);
			}
		}

		for (Module m : ModuleManager.all()) if (m.isEnabled()) {
			try { m.onTick(); } catch (Exception e) { LOGGER.warn("Module {} tick failed", m.name, e); }
		}

		ConfigManager.autosave();
	}

}
