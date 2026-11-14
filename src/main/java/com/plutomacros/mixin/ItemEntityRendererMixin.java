package com.plutomacros.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.plutomacros.duck.MaceFlag;
import com.plutomacros.duck.MaceScale;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws dropped maces bigger.
 *
 * <p>Everything here is optional ({@code require = 0} and {@code "required": false} in the mixin config):
 * if a future game version changes these methods the mace simply stays normal sized instead of
 * crashing the game.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

	/** Remember whether this dropped item is a mace while the render state is filled in. */
	@Inject(
			method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
			at = @At("TAIL"),
			require = 0)
	private void plutomacros$flagMace(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
		if ((Object) state instanceof MaceFlag flag) {
			flag.plutomacros$setMace(entity.getItem().is(Items.MACE));
		}
	}

	/** Scale up from the entity's feet, so the mace never sinks into the floor. */
	@Inject(
			method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
			at = @At("HEAD"),
			require = 0)
	private void plutomacros$growBefore(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
	                                    CameraRenderState camera, CallbackInfo ci) {
		float scale = MaceScale.of(state);
		if (scale != 1.0f) {
			poseStack.pushPose();
			poseStack.scale(scale, scale, scale);
		}
	}

	@Inject(
			method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
			at = @At("RETURN"),
			require = 0)
	private void plutomacros$growAfter(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
	                                   CameraRenderState camera, CallbackInfo ci) {
		if (MaceScale.of(state) != 1.0f) {
			poseStack.popPose();
		}
	}
}
