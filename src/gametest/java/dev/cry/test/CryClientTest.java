package dev.cry.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cry.client.ModuleManager;
import dev.cry.client.cosmetics.Cosmetics;
import dev.cry.client.cosmetics.Emotes;
import dev.cry.client.hub.CryHubScreen;
import dev.cry.client.progress.Progress;
import dev.cry.client.quest.QuestManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import org.spongepowered.asm.mixin.MixinEnvironment;

public class CryClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.getInput().resizeWindow(1280, 720);
		ctx.runOnClient(mc -> MixinEnvironment.getCurrentEnvironment().audit());
		if (System.getenv("CRYFILM") != null) { film(ctx, Float.parseFloat(System.getenv("CRYFILM"))); return; }
		// --- menu switch: Cry <-> vanilla, and Back always returns to the chosen menu
		ctx.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
		ctx.waitTicks(5);
		System.out.println("CRYTEST menu start = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.runOnClient(mc -> dev.cry.client.menu.CryTitleScreen.setVanilla(true));
		ctx.waitTicks(5);
		System.out.println("CRYTEST menu after switch on = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.takeScreenshot("00_vanilla_menu_switch");
		double sc = ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		ctx.getInput().setCursorPos(12 * sc, ctx.computeOnClient(mc -> (double) mc.getWindow().getGuiScaledHeight() - 20) * sc);
		ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(5);
		System.out.println("CRYTEST menu after clicking switch = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(mc.gui.screen(), mc.options)));
		ctx.waitTicks(5);
		ctx.runOnClient(mc -> mc.gui.screen().onClose());
		ctx.waitTicks(5);
		System.out.println("CRYTEST menu after Options->Done = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
		ctx.waitTicks(3);
		System.out.println("CRYTEST menu after new TitleScreen = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.takeScreenshot("00_cry_menu_early");
		ctx.waitTicks(60);
		ctx.getInput().setCursorPos(640, 560);
		ctx.waitTicks(30);
		ctx.takeScreenshot("00_cry_menu");
		ctx.getInput().setCursorPos(60, 80);
		ctx.waitTicks(30);
		ctx.takeScreenshot("00_cry_menu_parallax");
		// real Delete key on the title screen -> 3D intro -> menu
		ctx.getInput().pressKey(InputConstants.KEY_DELETE);
		for (int i = 0; i < 12; i++) {
			ctx.waitTicks(5);
			ctx.takeScreenshot("00_intro_" + (char) ('a' + i));
		}
		System.out.println("CRYTEST after intro = " + ctx.computeOnClient(mc -> mc.gui.screen().getClass().getSimpleName()));
		ctx.getInput().pressKey(InputConstants.KEY_ESCAPE);
		ctx.waitTicks(10);
		System.out.println("CRYTEST after esc = " + ctx.computeOnClient(mc -> "" + mc.gui.screen()));

		ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.qol.Screenshots.class).setEnabled(false));
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			ctx.waitTicks(40);
			var srv = sp.getServer();
			srv.runCommand("gamemode survival @a");
			srv.runCommand("time set 6000");
			ctx.waitTicks(20);
			System.out.println("CRYTEST tears after join = " + ctx.computeOnClient(mc -> Progress.get().tears));
			srv.runOnServer(s -> ((net.minecraft.client.server.IntegratedServer) s).setWorldAllowCommands(true));
			ctx.waitTicks(20);
			System.out.println("CRYTEST blocked (cheats on) = " + ctx.computeOnClient(mc -> QuestManager.blockedReason()));
			srv.runCommand("gamemode creative @a");
			ctx.waitTicks(10);
			System.out.println("CRYTEST blocked (creative) = " + ctx.computeOnClient(mc -> QuestManager.blockedReason()));
			srv.runCommand("gamemode survival @a");
			srv.runOnServer(s -> ((net.minecraft.client.server.IntegratedServer) s).setWorldAllowCommands(false));
			ctx.waitTicks(20);
			System.out.println("CRYTEST blocked (cheats off) = " + ctx.computeOnClient(mc -> QuestManager.blockedReason()));

			// force a known quest set to test tracking
			ctx.runOnClient(mc -> {
				var d = Progress.get();
				QuestManager.ensureToday();
				d.quests.clear();
				d.quests.add(new Progress.QuestSlot("mine_sand"));
				d.quests.add(new Progress.QuestSlot("kill_zombies"));
				d.quests.add(new Progress.QuestSlot("jump_100"));
			});
			// mine dirt: stand on grass, break blocks around via the real game mode
			srv.runCommand("fill ~-3 ~ ~-3 ~3 ~2 ~3 dirt");
			srv.runCommand("fill ~-1 ~ ~-1 ~1 ~1 ~1 air");
			ctx.waitTicks(10);
			ctx.runOnClient(mc -> {
				var pos = mc.player.blockPosition();
				int n = 0;
				for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 0; y <= 2; y++) {
					var p = pos.offset(x, y, z);
					if (mc.level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.DIRT) && n < 20) { mc.gameMode.destroyBlock(p); n++; }
				}
			});
			ctx.waitTicks(5);
			// kill zombies: summon weak zombies in front and hit them
			for (int i = 0; i < 5; i++) {
				srv.runCommand("summon zombie ~ ~ ~2 {NoAI:1b,Health:1f,IsBaby:0b}");
				ctx.waitTicks(5);
				ctx.runOnClient(mc -> {
					var z = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, mc.player.getBoundingBox().inflate(5)).stream().findFirst().orElse(null);
					if (z != null) mc.gameMode.attack(mc.player, z);
				});
				ctx.waitTicks(15);
			}
			srv.runCommand("fill ~-4 ~ ~-4 ~4 ~3 ~4 air");
			ctx.waitTicks(5);
			// jump a few times
			for (int i = 0; i < 5; i++) { ctx.getInput().holdKeyFor(InputConstants.KEY_SPACE, 2); ctx.waitTicks(12); }
			ctx.waitTicks(5);
			System.out.println("CRYTEST quests = " + ctx.computeOnClient(mc -> {
				StringBuilder sb = new StringBuilder();
				for (var s : Progress.get().quests) sb.append(s.id).append('=').append(s.progress).append(s.done ? "(done) " : " ");
				return sb.toString();
			}) + " tears=" + ctx.computeOnClient(mc -> Progress.get().tears));
			ctx.takeScreenshot("01_quest_hud_and_toast");

			// hub quests tab
			ctx.setScreen(() -> new CryHubScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("02_hub_quests");
			// give tears, buy + equip things
			ctx.runOnClient(mc -> {
				Progress.get().tears += 5000;
				for (String id : new String[] { "cape_galaxy", "hat_crown", "emote_floss", "emote_dab" }) Cosmetics.buy(Cosmetics.get(id));
				Progress.get().cape = "cape_galaxy";
				Progress.get().hat = "hat_crown";
			});
			ctx.runOnClient(mc -> { try { var f = CryHubScreen.class.getDeclaredField("tab"); f.setAccessible(true); f.set(null, 1); } catch (Exception e) { throw new RuntimeException(e); } });
			ctx.setScreen(() -> new CryHubScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("03_hub_capes");
			ctx.runOnClient(mc -> { try { var f = CryHubScreen.class.getDeclaredField("tab"); f.setAccessible(true); f.set(null, 2); } catch (Exception e) { throw new RuntimeException(e); } });
			ctx.setScreen(() -> new CryHubScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("04_hub_hats");
			ctx.setScreen(() -> null);

			// third person front: see cape + hat + emote (bright, open area)
			srv.runCommand("time set 6000");
			srv.runCommand("fill ~-8 ~ ~-8 ~8 ~5 ~8 air");
			srv.runCommand("item replace entity @a weapon.mainhand with air");
			ctx.runOnClient(mc -> { ModuleManager.FULLBRIGHT.setEnabled(true); ModuleManager.get(dev.cry.client.module.hud.QuestHud.class).setEnabled(false); mc.gui.hud.getChat().clearMessages(false); });
			for (String hat : new String[] { "hat_crown", "hat_tophat", "hat_wizard", "hat_halo", "hat_cat", "hat_cap" }) {
				ctx.runOnClient(mc -> { Progress.get().owned.add(hat); Progress.get().hat = hat; mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); });
				ctx.waitTicks(4);
				ctx.takeScreenshot("05_hat_" + hat);
			}
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(5);
			ctx.takeScreenshot("06_cape_back");
			for (String cape : new String[] { "cape_flame", "cape_ocean", "cape_aurora", "cape_thunder", "cape_frost", "cape_enchanted", "cape_gold", "cape_sakura" }) {
				ctx.runOnClient(mc -> { Progress.get().owned.add(cape); Progress.get().cape = cape; });
				ctx.waitTicks(3);
				ctx.takeScreenshot("07_" + cape);
			}
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			for (String em : new String[] { "emote_wave", "emote_dab", "emote_floss", "emote_tpose", "emote_cheer" }) {
				ctx.runOnClient(mc -> { Progress.get().owned.add(em); Emotes.play(em); });
				ctx.waitTicks(12);
				ctx.takeScreenshot("08_" + em);
				ctx.runOnClient(mc -> Emotes.stop());
			}
			// damage numbers: SkyBlock style, then Terminal style
			ctx.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(false); mc.player.setYRot(0); mc.player.setXRot(10); ModuleManager.get(dev.cry.client.module.render.DamageNumbers.class).setEnabled(true); });
			srv.runCommand("execute as @p at @s run summon zombie ~-0.6 ~ ~2.4 {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}]}");
			srv.runCommand("execute as @p at @s run summon zombie ~1.2 ~ ~2.6 {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}]}");
			srv.runCommand("item replace entity @p weapon.mainhand with diamond_sword");
			ctx.waitTicks(10);
			for (String style : new String[] { "SkyBlock", "Terminal" }) {
				ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.render.DamageNumbers.class).style.set(style));
				for (int i = 0; i < 4; i++) {
					ctx.runOnClient(mc -> {
						var zs = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, mc.player.getBoundingBox().inflate(5));
						if (!zs.isEmpty()) mc.gameMode.attack(mc.player, zs.get(0));
					});
					ctx.waitTicks(4);
					ctx.runOnClient(mc -> {
						var zs = mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, mc.player.getBoundingBox().inflate(5));
						if (zs.size() > 1) mc.gameMode.attack(mc.player, zs.get(1));
					});
					ctx.waitTicks(4);
				}
				ctx.takeScreenshot("08_damage_" + style.toLowerCase());
				ctx.waitTicks(30);
			}
			System.out.println("CRYTEST damage pops = " + ctx.computeOnClient(mc -> ModuleManager.get(dev.cry.client.module.render.DamageNumbers.class).pops.size()));
			srv.runCommand("kill @e[type=zombie]");
			ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.render.DamageNumbers.class).setEnabled(false));
			// open animation mid-way
			ctx.runOnClient(mc -> { ModuleManager.CLICK_GUI.openAnim.set("Pop"); ModuleManager.CLICK_GUI.animSpeed.set(800.0); mc.gui.setScreen(new dev.cry.client.gui.ClickGuiScreen(null)); });
			ctx.waitTicks(4);
			ctx.takeScreenshot("08c_open_anim_mid");
			ctx.waitTicks(20);
			ctx.takeScreenshot("08d_open_anim_done");
			ctx.runOnClient(mc -> ModuleManager.CLICK_GUI.animSpeed.set(260.0));
			ctx.setScreen(() -> null);
			ctx.waitTicks(3);
			// custom fog
			ctx.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(false); mc.player.setYRot(30); mc.player.setXRot(-5); ModuleManager.get(dev.cry.client.module.render.CustomFog.class).setEnabled(true); });
			ctx.waitTicks(10);
			ctx.takeScreenshot("09_custom_fog");
			ctx.runOnClient(mc -> { var f = ModuleManager.get(dev.cry.client.module.render.CustomFog.class); f.color.set(0xFFB23A2E); f.end.set(60.0); });
			ctx.waitTicks(5);
			ctx.takeScreenshot("09b_custom_fog_red");
			ctx.runOnClient(mc -> { var f = ModuleManager.get(dev.cry.client.module.render.CustomFog.class); f.color.set(0xFFA3A8AE); f.end.set(110.0); });
			srv.runCommand("time set 18000");
			ctx.waitTicks(10);
			ctx.takeScreenshot("09c_custom_fog_night");
			srv.runCommand("time set 6000");
			ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.render.CustomFog.class).setEnabled(false));
			// freecam: W moves the camera, the player stays put
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); ModuleManager.get(dev.cry.client.module.world.Freecam.class).setEnabled(true); });
			var before = ctx.computeOnClient(mc -> mc.player.position());
			ctx.getInput().holdKey(InputConstants.KEY_W);
			ctx.getInput().holdKey(InputConstants.KEY_SPACE);
			ctx.waitTicks(15);
			ctx.getInput().releaseKey(InputConstants.KEY_W);
			ctx.getInput().releaseKey(InputConstants.KEY_SPACE);
			ctx.waitTicks(5);
			ctx.getInput().moveCursor(400, 0);
			ctx.waitTicks(3);
			ctx.runOnClient(mc -> {
				var f = ModuleManager.get(dev.cry.client.module.world.Freecam.class);
				System.out.println("CRYTEST freecam on=" + f.isEnabled() + " player moved=" + mc.player.position().distanceTo(before)
						+ " cam=" + mc.gameRenderer.mainCamera().position() + " eye=" + mc.player.getEyePosition() + " yaw cam=" + f.yaw + " player=" + mc.player.getYRot());
			});
			ctx.takeScreenshot("10_freecam");
			ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.world.Freecam.class).setEnabled(false));
			ctx.waitTicks(3);
			ctx.runOnClient(mc -> { mc.gui.hud.getChat().clearMessages(false); mc.gui.setScreen(new dev.cry.client.gui.ClickGuiScreen(null)); });
			ctx.waitTicks(15);
			ctx.takeScreenshot("11_clickgui");
			for (dev.cry.client.module.Module mod : new dev.cry.client.module.Module[] {ModuleManager.CLICK_GUI, ModuleManager.get(dev.cry.client.module.render.CustomFog.class), ModuleManager.get(dev.cry.client.module.client.MainMenu.class)}) {
				ctx.runOnClient(mc -> ((dev.cry.client.gui.ClickGuiScreen) mc.gui.screen()).openWindow(mod));
				ctx.waitTicks(20);
				ctx.takeScreenshot("11_settings_" + mod.name.replace(" ", ""));
			}
			ctx.setScreen(() -> null);
			// Delete in a world, then skip with a click
			ctx.getInput().pressKey(InputConstants.KEY_DELETE);
			ctx.waitTicks(3);
			ctx.takeScreenshot("12_intro_world");
			ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			ctx.waitTicks(20);
			ctx.takeScreenshot("12_intro_skipped");
			ctx.setScreen(() -> null);
			ctx.runOnClient(mc -> ModuleManager.CLICK_GUI.intro.set("Off"));
			ctx.waitTicks(3);
			ctx.getInput().pressKey(InputConstants.KEY_DELETE);
			ctx.waitTicks(12);
			ctx.takeScreenshot("12_intro_off");
			ctx.setScreen(() -> new dev.cry.client.gui.HudEditorScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("13_hud_editor");
			ctx.getInput().pressKey(InputConstants.KEY_B);
			ctx.waitTicks(4);
			ctx.setScreen(() -> new dev.cry.client.waypoint.WaypointScreen(null));
			ctx.waitTicks(10);
			ctx.takeScreenshot("14_waypoints");
			ctx.setScreen(() -> new dev.cry.client.screenshot.ScreenshotScreen(null));
			ctx.waitTicks(20);
			ctx.takeScreenshot("15_screenshots");
			ctx.setScreen(() -> null);
			ctx.waitTicks(3);
			// emote wheel via the real V key
			ctx.getInput().holdKey(InputConstants.KEY_V);
			ctx.waitTicks(5);
			ctx.takeScreenshot("09_emote_wheel");
			ctx.getInput().releaseKey(InputConstants.KEY_V);
			ctx.waitTicks(3);
			ctx.runOnClient(mc -> ModuleManager.get(dev.cry.client.module.client.MainMenu.class).setEnabled(false));
		}
	}

	/** Gives the background threads time to unpack the next picture. */
	private static void settle() { try { Thread.sleep(90); } catch (InterruptedException e) { throw new RuntimeException(e); } }

	/** Steps the intro and the title screen frame by frame (only when CRYFILM is set to the time step). */
	private static void film(ClientGameTestContext ctx, float step) {
		if (System.getenv("CRYMENU") != null) {
			float ms = Float.parseFloat(System.getenv("CRYMENU"));
			dev.cry.client.menu.CryTitleScreen.fixedTime = 0;
			ctx.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
			ctx.waitTicks(10);
			for (int i = 0; i * ms < 7; i++) {
				dev.cry.client.menu.CryTitleScreen.fixedTime = i * ms;
				settle();
				ctx.waitTick();
				ctx.takeScreenshot(String.format("menu_%04d", i));
			}
			dev.cry.client.menu.CryTitleScreen.fixedTime = -1;
		}
		dev.cry.client.gui.Intro.fixedTime = 0;
		ctx.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
		ctx.runOnClient(mc -> mc.gui.setScreen(dev.cry.client.gui.ClickGuiScreen.withIntro(mc.gui.screen())));
		ctx.waitTicks(10);
		for (int i = 0; i * step < 3.05f; i++) {
			dev.cry.client.gui.Intro.fixedTime = i * step;
			settle();
			ctx.waitTick();
			ctx.takeScreenshot(String.format("film_%04d", i));
		}
		dev.cry.client.gui.Intro.fixedTime = 9;
		float gs = System.getenv("CRYGHOST") == null ? 4.4f : Float.parseFloat(System.getenv("CRYGHOST"));
		for (int i = 0; i * gs < 13; i++) {
			dev.cry.client.gui.ClickGuiScreen.ghostTime = i * gs;
			ctx.waitTick();
			ctx.takeScreenshot(String.format("ghost_%04d", i));
		}
		dev.cry.client.gui.ClickGuiScreen.ghostTime = -1;
		dev.cry.client.gui.Intro.fixedTime = -1;
		ctx.runOnClient(mc -> { ModuleManager.get(dev.cry.client.module.client.MainMenu.class).setEnabled(false); mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); });
		ctx.waitTicks(3);
	}
}
