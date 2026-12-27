package dev.cry.client.mixin;

import dev.cry.client.ModuleManager;
import dev.cry.client.module.qol.Scoreboard;
import dev.cry.client.module.render.NoOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {
	@Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void cry$noOverlay(GuiGraphicsExtractor g, Identifier texture, float alpha, CallbackInfo ci) {
		NoOverlay n = ModuleManager.NO_OVERLAY;
		if (!ModuleManager.on(n)) return;
		String path = texture.getPath();
		if (n.pumpkin.get() && path.contains("pumpkinblur")) ci.cancel();
		else if (n.powderSnow.get() && path.contains("powder_snow_outline")) ci.cancel();
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("HEAD"))
	private void cry$scoreboardScalePush(GuiGraphicsExtractor g, Objective objective, CallbackInfo ci) {
		g.pose().pushMatrix();
		Scoreboard s = ModuleManager.SCOREBOARD;
		if (ModuleManager.on(s)) {
			float sc = s.scale.getFloat();
			float ax = g.guiWidth(), ay = g.guiHeight() / 2f;
			g.pose().translate(ax, ay);
			g.pose().scale(sc, sc);
			g.pose().translate(-ax, -ay);
		}
	}

	@Inject(method = "displayScoreboardSidebar", at = @At("TAIL"))
	private void cry$scoreboardScalePop(GuiGraphicsExtractor g, Objective objective, CallbackInfo ci) {
		g.pose().popMatrix();
	}
}
