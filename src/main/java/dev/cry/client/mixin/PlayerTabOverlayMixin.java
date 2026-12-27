package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.util.NameReplacer;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void cry$nickname(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		var n = ModuleManager.NICKNAME;
		if (ModuleManager.on(n) && n.tab.get()) cir.setReturnValue(NameReplacer.replace(cir.getReturnValue()));
	}
}
