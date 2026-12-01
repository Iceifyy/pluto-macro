package com.plutomacros.mixin;

import com.plutomacros.module.Delays;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears the pause the game puts after a swing, so holding the attack button swings again at once.
 *
 * <p>Optional like the other mixins: if a game version changes this, the module just does nothing.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftHitDelayMixin {
	@Shadow
	private int missTime;

	@Inject(method = "tick", at = @At("HEAD"), require = 0)
	private void plutomacros$noHitDelay(CallbackInfo ci) {
		if (Delays.noHitDelay()) {
			this.missTime = 0;
		}
	}
}
