package com.plutomacros.mixin;

import com.plutomacros.module.Hitboxes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game grows an entity's hitbox by this "pick radius" when it checks what the crosshair points at.
 * Hitboxes adds to it.
 *
 * <p>Optional like the other mixins ({@code "required": false} in the mixin config): if a game version
 * changes this method the module just does nothing instead of crashing.
 */
@Mixin(Entity.class)
public abstract class EntityPickRadiusMixin {

	@Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true, require = 0)
	private void plutomacros$growHitbox(CallbackInfoReturnable<Float> cir) {
		float extra = Hitboxes.extraMargin((Entity) (Object) this);
		if (extra > 0F) {
			cir.setReturnValue(cir.getReturnValueF() + extra);
		}
	}
}
