package com.plutomacros.mixin;

import com.plutomacros.module.Delays;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears the short pause the game puts between two jumps, for your own player only.
 *
 * <p>Optional like the other mixins: if a game version changes this, the module just does nothing.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityJumpDelayMixin {
	@Shadow
	protected int noJumpDelay;

	@Inject(method = "aiStep", at = @At("HEAD"), require = 0)
	private void plutomacros$noJumpDelay(CallbackInfo ci) {
		if (Delays.isLocalPlayer((LivingEntity) (Object) this) && Delays.noJumpDelay()) {
			this.noJumpDelay = 0;
		}
	}
}
