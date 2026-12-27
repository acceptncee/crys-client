package dev.cry.client;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.module.client.*;
import dev.cry.client.module.hud.*;
import dev.cry.client.module.qol.*;
import dev.cry.client.module.render.*;
import dev.cry.client.module.world.*;
import dev.cry.client.module.performance.*;
import java.util.*;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	private static final Map<Class<?>, Module> BY_CLASS = new HashMap<>();

	// Quick access for mixins
	public static Fullbright FULLBRIGHT;
	public static Particles PARTICLES;
	public static SlowSwing SLOW_SWING;
	public static Zoom ZOOM;
	public static LowFire LOW_FIRE;
	public static NoHurtCam NO_HURT_CAM;
	public static NoOverlay NO_OVERLAY;
	public static ClearWeather CLEAR_WEATHER;
	public static NoFog NO_FOG;
	public static BlockOutline BLOCK_OUTLINE;
	public static Crosshair CROSSHAIR;
	public static ToggleSprint TOGGLE_SPRINT;
	public static Nickname NICKNAME;
	public static Scoreboard SCOREBOARD;
	public static ChatTweaks CHAT;
	public static ClickGui CLICK_GUI;
	public static HudEditorModule HUD_EDITOR;
	public static ThemeModule THEME;
	public static HeldItem HELD_ITEM;
	public static ItemColors ITEM_COLORS;
	public static LowShield LOW_SHIELD;
	public static SkyChanger SKY;
	public static TimeChanger TIME;
	public static OwnNametag OWN_NAMETAG;
	public static LowHealth LOW_HEALTH;
	public static TabPing TAB_PING;
	public static Atmosphere ATMOSPHERE;
	public static FpsSettings FPS;

	private ModuleManager() {}

	public static void init() {
		// Render
		FULLBRIGHT = reg(new Fullbright());
		PARTICLES = reg(new Particles());
		SLOW_SWING = reg(new SlowSwing());
		ZOOM = reg(new Zoom());
		CROSSHAIR = reg(new Crosshair());
		BLOCK_OUTLINE = reg(new BlockOutline());
		LOW_FIRE = reg(new LowFire());
		LOW_SHIELD = reg(new LowShield());
		NO_HURT_CAM = reg(new NoHurtCam());
		NO_OVERLAY = reg(new NoOverlay());
		NO_FOG = reg(new NoFog());
		reg(new dev.cry.client.module.render.CustomFog());
		CLEAR_WEATHER = reg(new ClearWeather());
		SKY = reg(new SkyChanger());
		TIME = reg(new TimeChanger());
		ATMOSPHERE = reg(new Atmosphere());
		OWN_NAMETAG = reg(new OwnNametag());
		LOW_HEALTH = reg(new LowHealth());
		reg(new dev.cry.client.module.render.DamageNumbers());
		HELD_ITEM = reg(new HeldItem());
		ITEM_COLORS = reg(new ItemColors());
		// Performance
		FPS = reg(new FpsSettings());
		reg(new ModEntry("Sodium", "sodium", "The biggest FPS boost: rewrites how chunks are drawn.", "sodium"));
		reg(new ModEntry("Entity Culling", "entityculling", "Skips drawing mobs and chests hidden behind walls.", "entityculling"));
		reg(new ModEntry("Lithium", "lithium", "Faster game logic (physics, mobs, chunks), great in singleplayer and hosted worlds.", "lithium"));
		reg(new ModEntry("ImmediatelyFast", "immediatelyfast", "Faster drawing of HUD, text, signs, maps and entities.", "immediatelyfast"));
		reg(new ModEntry("More Culling", "moreculling", "Skips drawing block faces and leaves you can't see.", "moreculling"));
		reg(new ModEntry("FerriteCore", "ferritecore", "Uses way less RAM, fewer lag spikes.", "ferrite-core"));
		reg(new ModEntry("Dynamic FPS", "dynamic_fps", "Lowers FPS when the game is in the background or minimized, so your PC stays cool.", "dynamic-fps"));
		reg(new ModEntry("BadOptimizations", "badoptimizations", "Lots of small render optimizations (lightmap, sky, entity updates).", "badoptimizations"));
		reg(new ModEntry("All Mods", "modmenu", "Mod Menu: the full list of mods and their settings.", "modmenu") {
			{ if (installed) { settings.clear(); add(new dev.cry.client.setting.ActionSetting("Open mod list", "Every mod that's loaded", () -> mc.gui.setScreen(dev.cry.client.util.ModMenuCompat.list(mc.gui.screen())))); } }
		});
		// HUD
		reg(new QuestHud());
		reg(new ArmorHud());
		reg(new PotionHud());
		reg(new FpsHud());
		reg(new PingHud());
		reg(new CpsHud());
		reg(new CoordsHud());
		reg(new KeystrokesHud());
		reg(new ClockHud());
		reg(new ServerHud());
		reg(new PlaytimeHud());
		reg(new SpeedHud());
		reg(new ArrowHud());
		reg(new ModuleListHud());
		reg(new CompassHud());
		reg(new ReachHud());
		reg(new ComboHud());
		reg(new SaturationHud());
		reg(new MemoryHud());
		reg(new DayHud());
		// QOL / Chat
		TOGGLE_SPRINT = reg(new ToggleSprint());
		NICKNAME = reg(new Nickname());
		SCOREBOARD = reg(new Scoreboard());
		CHAT = reg(new ChatTweaks());
		reg(new DurabilityWarning());
		reg(new AutoReconnect());
		reg(new dev.cry.client.module.qol.HypixelSafeMode());
		reg(new Screenshots());
		TAB_PING = reg(new TabPing());
		// World
		reg(new Waypoints());
		reg(new dev.cry.client.module.world.Freecam());
		reg(new HostWorld());
		// Client
		THEME = reg(new ThemeModule());
		reg(new MainMenu());
		reg(new CosmeticsModule());
		CLICK_GUI = reg(new ClickGui());
		HUD_EDITOR = reg(new HudEditorModule());
	}

	private static <M extends Module> M reg(M m) {
		MODULES.add(m);
		BY_CLASS.put(m.getClass(), m);
		return m;
	}

	public static List<Module> all() { return MODULES; }

	public static List<Module> byCategory(Category c) {
		return MODULES.stream().filter(m -> m.category == c).toList();
	}

	public static List<HudModule> hud() {
		return MODULES.stream().filter(m -> m instanceof HudModule).map(m -> (HudModule) m).toList();
	}

	@SuppressWarnings("unchecked")
	public static <M extends Module> M get(Class<M> c) { return (M) BY_CLASS.get(c); }

	/** Null-safe "is this module on" for mixins (they can run before init). */
	public static boolean on(Module m) { return m != null && m.isEnabled(); }
}
