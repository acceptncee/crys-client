package dev.cry.client.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws your equipped hat on your head. */
public class HatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public HatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || state.id != mc.player.getId() || state.isInvisible) return;
		if (!state.headEquipment.isEmpty() && Cosmetics.previewHat == null) return; // helmet on: hide the hat
		var mod = dev.cry.client.ModuleManager.get(dev.cry.client.module.client.CosmeticsModule.class);
		if (mod != null && !mod.showHat.get() && Cosmetics.previewHat == null) return;
		Hats.Hat hat = Hats.get(Cosmetics.activeHat());
		if (hat == null) return;
		poseStack.pushPose();
		getParentModel().root().translateAndRotate(poseStack);
		getParentModel().head.translateAndRotate(poseStack);
		var type = hat.glow() ? RenderTypes.eyes(hat.texture()) : RenderTypes.entityCutout(hat.texture());
		collector.submitModelPart(hat.part(), poseStack, type, hat.glow() ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY, null);
		poseStack.popPose();
	}
}
