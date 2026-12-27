package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.util.NameReplacer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void cry$nickname(CallbackInfoReturnable<Component> cir) {
		Object self = this;
		if (!(self instanceof AbstractClientPlayer p)) return; // client-side players only
		var n = ModuleManager.NICKNAME;
		if (!ModuleManager.on(n) || !n.nametag.get()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !p.getUUID().equals(mc.player.getUUID())) return;
		cir.setReturnValue(NameReplacer.replace(cir.getReturnValue()));
	}
}
