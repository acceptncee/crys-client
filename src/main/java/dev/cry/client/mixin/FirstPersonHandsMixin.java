package dev.cry.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cry.client.ModuleManager;
import dev.cry.client.module.render.HeldItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsMixin {
	private static boolean cry$isMain(HumanoidArm arm) {
		var p = Minecraft.getInstance().player;
		return p == null || arm == p.getMainArm();
	}

	@Inject(method = "applyItemArmTransform", at = @At("TAIL"))
	private void cry$itemTransform(PoseStack poseStack, HumanoidArm arm, float inverseArmHeight, CallbackInfo ci) {
		HeldItem h = ModuleManager.HELD_ITEM;
		if (ModuleManager.on(h)) h.apply(poseStack, arm, cry$isMain(arm));
		var ls = ModuleManager.LOW_SHIELD;
		var p = Minecraft.getInstance().player;
		if (ModuleManager.on(ls) && p != null && p.getItemHeldByArm(arm).is(net.minecraft.world.item.Items.SHIELD)) {
			boolean blocking = p.isUsingItem() && p.getUseItem().is(net.minecraft.world.item.Items.SHIELD);
			poseStack.translate(0f, -(blocking ? ls.blockingHeight.getFloat() : ls.height.getFloat()), 0f);
			if (ls.smaller.get()) poseStack.scale(0.8f, 0.8f, 0.8f);
		}
	}

	@ModifyVariable(method = "applyItemArmTransform", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float cry$noEquipAnim(float inverseArmHeight) {
		HeldItem h = ModuleManager.HELD_ITEM;
		return ModuleManager.on(h) && h.noEquipAnim.get() ? 0f : inverseArmHeight;
	}

	@Inject(method = "renderPlayerArm", at = @At("HEAD"))
	private void cry$armTransform(PoseStack poseStack, SubmitNodeCollector collector, int light, float inverseArmHeight, float attack, HumanoidArm arm, PlayerRenderState state, CallbackInfo ci) {
		HeldItem h = ModuleManager.HELD_ITEM;
		if (ModuleManager.on(h) && h.emptyHand.get()) h.apply(poseStack, arm, cry$isMain(arm));
	}
}
