package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
	@Inject(method = "shouldShowName", at = @At("RETURN"), cancellable = true)
	private void cry$ownNametag(@org.spongepowered.asm.mixin.injection.Coerce Object entity, double dist, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (ModuleManager.on(ModuleManager.OWN_NAMETAG) && entity == mc.player && !mc.options.getCameraType().isFirstPerson() && !mc.gui.hud.isHidden())
			cir.setReturnValue(true);
	}

	/** Your Cry Client cape + spin emote (only applied to you). */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void cry$cosmetics(@org.spongepowered.asm.mixin.injection.Coerce Object entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || state.id != mc.player.getId()) return;
		var mod = ModuleManager.get(dev.cry.client.module.client.CosmeticsModule.class);
		var tex = (mod == null || mod.showCape.get() || dev.cry.client.cosmetics.Cosmetics.previewCape != null)
			? dev.cry.client.cosmetics.CapeTextures.get(dev.cry.client.cosmetics.Cosmetics.activeCape()) : null;
		if (tex != null) {
			PlayerSkin s = state.skin;
			ClientAsset.ResourceTexture cape = new ClientAsset.ResourceTexture(tex, tex);
			boolean elytra = mod == null || mod.elytra.get();
			state.skin = new PlayerSkin(s.body(), cape, elytra ? cape : s.elytra(), s.model(), s.secure());
			state.showCape = true;
		}
		float spin = dev.cry.client.cosmetics.Emotes.bodySpin();
		if (spin != 0) state.bodyRot += spin;
	}
}
