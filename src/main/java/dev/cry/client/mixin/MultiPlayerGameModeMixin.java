package dev.cry.client.mixin;

import dev.cry.client.quest.QuestManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
	@Unique private BlockState cry$breaking;
	@Unique private boolean cry$placingBlock;

	@Inject(method = "destroyBlock", at = @At("HEAD"))
	private void cry$beforeBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		var level = Minecraft.getInstance().level;
		cry$breaking = level == null ? null : level.getBlockState(pos);
	}

	@Inject(method = "destroyBlock", at = @At("RETURN"))
	private void cry$afterBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && cry$breaking != null && !cry$breaking.isAir()) QuestManager.onBlockBroken(cry$breaking);
		cry$breaking = null;
	}

	@Inject(method = "useItemOn", at = @At("HEAD"))
	private void cry$beforeUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		cry$placingBlock = player.getItemInHand(hand).getItem() instanceof BlockItem;
	}

	@Inject(method = "useItemOn", at = @At("RETURN"))
	private void cry$afterUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (cry$placingBlock && cir.getReturnValue().consumesAction()) QuestManager.onBlockPlaced();
		cry$placingBlock = false;
	}
}
