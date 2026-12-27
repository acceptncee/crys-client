package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.menu.CryTitleScreen;
import dev.cry.client.module.client.MainMenu;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public class GuiScreenMixin {
	/** Swap the vanilla title screen for Cry Client's. */
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen cry$titleScreen(Screen screen) {
		if (screen instanceof TitleScreen) {
			MainMenu m = ModuleManager.get(MainMenu.class);
			// Every way back to the title screen (Back buttons, disconnects, quitting a world) lands on the Cry menu,
			// unless the "Vanilla menu" switch is on.
			if (ModuleManager.on(m) && !m.vanilla.get()) return new CryTitleScreen();
		}
		return screen;
	}
}
